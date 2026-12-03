package io.diagridlabs.workflows;

import io.dapr.workflows.client.DaprWorkflowClient;
import io.dapr.workflows.client.WorkflowInstanceStatus;
import io.restassured.RestAssured;
import io.restassured.response.Response;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.Duration;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

import static io.restassured.RestAssured.given;
import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Pins the exact HTTP payloads, content types and the JSON stored by Dapr for workflow
 * inputs and outputs, so the Spring Boot 3 to 4 (Jackson 2 to 3) move cannot change them unnoticed.
 */
@SpringBootTest(classes = {TestWorkflowsApplication.class,
        DaprTestContainersConfig.class},
        webEnvironment = SpringBootTest.WebEnvironment.DEFINED_PORT)
class WorkflowOutputsCharacterizationTests {

  private static final String G = "(?:Hello|Hi|Hey|Hola|Bonjour|Ciao|GutenTag|Konnichiwa)";

  @Autowired
  private DaprWorkflowClient workflowClient;

  @BeforeEach
  void setUp() {
    RestAssured.baseURI = "http://localhost:8080";
    org.testcontainers.Testcontainers.exposeHostPorts(8080);
  }

  private static void assertMatches(String regex, String actual) {
    assertTrue(Pattern.matches(regex, actual), "expected /" + regex + "/ but was: " + actual);
  }

  @Test
  void chainBodyIsPlainTextAndStoredAsJsonString() {
    Response response = given().queryParam("name", "World").when().post("/chain");

    response.then().statusCode(200);
    assertTrue(response.contentType().startsWith("text/plain"), response.contentType());
    // Three chained activities each prepend one greeting; the name stays last.
    assertMatches(G + " " + G + " " + G + " World", response.asString());
  }

  @Test
  void chainStoresInputAndOutputAsJsonStrings() throws Exception {
    String instanceId = workflowClient.scheduleNewWorkflow(ChainWorkflow.class, "World");
    WorkflowInstanceStatus status = workflowClient.waitForInstanceCompletion(instanceId, Duration.ofSeconds(10), true);

    assertEquals("COMPLETED", status.getRuntimeStatus().name());
    assertEquals("\"World\"", status.getSerializedInput());
    assertMatches("\"" + G + " " + G + " " + G + " World\"", status.getSerializedOutput());
  }

  @Test
  void fanOutFanInBodyIsExactJsonArrayInInputOrder() {
    Response response = given().queryParam("cities", "Amsterdam", "London", "New York")
            .when().post("/fanout-fanin");

    response.then().statusCode(200);
    assertTrue(response.contentType().startsWith("application/json"), response.contentType());
    assertMatches("\\[\"" + G + " Amsterdam\",\"" + G + " London\",\"" + G + " New York\"\\]",
            response.asString());
  }

  @Test
  void fanOutFanInStoresInputAndOutputAsJsonArrays() throws Exception {
    String instanceId = workflowClient.scheduleNewWorkflow(FanOutFanInWorkflow.class,
            new String[]{"Amsterdam", "London", "New York"});
    WorkflowInstanceStatus status = workflowClient.waitForInstanceCompletion(instanceId, Duration.ofSeconds(10), true);

    assertEquals("COMPLETED", status.getRuntimeStatus().name());
    assertEquals("[\"Amsterdam\",\"London\",\"New York\"]", status.getSerializedInput());
    assertMatches("\\[\"" + G + " Amsterdam\",\"" + G + " London\",\"" + G + " New York\"\\]",
            status.getSerializedOutput());
  }

  @Test
  void monitorBodyIsPlainTextDoneAndStoredAsJsonString() throws Exception {
    Response response = given().queryParam("counter", 8).when().post("/monitor");

    response.then().statusCode(200);
    assertTrue(response.contentType().startsWith("text/plain"), response.contentType());
    assertEquals("Done", response.asString());

    String instanceId = workflowClient.scheduleNewWorkflow(MonitorWorkflow.class, 9);
    WorkflowInstanceStatus status = workflowClient.waitForInstanceCompletion(instanceId, Duration.ofSeconds(20), true);
    assertEquals("\"Done\"", status.getSerializedOutput());
  }

  @Test
  void externalStartReturnsInstanceIdAndStatusIsRunningUntilEventArrives() throws Exception {
    Response start = given().when().post("/external");
    start.then().statusCode(200);
    assertTrue(start.contentType().startsWith("text/plain"), start.contentType());
    String instanceId = start.asString();
    assertFalse(instanceId.isBlank());

    await().atMost(Duration.ofSeconds(10)).pollInterval(200, TimeUnit.MILLISECONDS).until(() ->
            "RUNNING".equals(given().queryParam("instanceId", instanceId)
                    .when().post("/external/status").then().statusCode(200).extract().asString()));

    String rejected = given().queryParam("instanceId", instanceId).queryParam("approve", false)
            .when().post("/external/event").then().statusCode(200).extract().asString();
    assertEquals("Rejected", rejected);

    assertEquals("COMPLETED", given().queryParam("instanceId", instanceId)
            .when().post("/external/status").then().statusCode(200).extract().asString());
    assertEquals("Rejected", given().queryParam("instanceId", instanceId)
            .when().post("/external/output").then().statusCode(200).extract().asString());

    WorkflowInstanceStatus status = workflowClient.getInstanceState(instanceId, true);
    assertEquals("\"Rejected\"", status.getSerializedOutput());
  }

  @Test
  void externalApprovedIsStoredAsJsonString() throws Exception {
    String instanceId = given().when().post("/external").then().statusCode(200).extract().asString();
    workflowClient.waitForInstanceStart(instanceId, Duration.ofSeconds(10), false);

    String approved = given().queryParam("instanceId", instanceId).queryParam("approve", true)
            .when().post("/external/event").then().statusCode(200).extract().asString();
    assertEquals("Approved", approved);
    assertEquals("\"Approved\"", workflowClient.getInstanceState(instanceId, true).getSerializedOutput());
  }

  @Test
  void statusOfUnknownInstanceCurrentlyReportsRunning() {
    String status = given().queryParam("instanceId", "does-not-exist")
            .when().post("/external/status").then().statusCode(200).extract().asString();
    // Recorded behavior: the client reports RUNNING for an unknown id, not the "N/A" branch.
    assertEquals("RUNNING", status);
  }

  @Test
  void missingRequiredParameterIsBadRequest() {
    given().when().post("/chain").then().statusCode(400);
    given().when().post("/monitor").then().statusCode(400);
  }
}
