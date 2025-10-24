package io.diagridlabs.workflows;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

import static io.restassured.RestAssured.given;
import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(classes = {TestWorkflowsApplication.class,
        DaprTestContainersConfig.class},
        webEnvironment = SpringBootTest.WebEnvironment.DEFINED_PORT)
class WorkflowsApplicationTests {


  @BeforeEach
  void setUp() {
    RestAssured.baseURI = "http://localhost:" + 8080;
    org.testcontainers.Testcontainers.exposeHostPorts(8080);
  }

  @Test
  void chainTest() {

    String result = given().contentType(ContentType.JSON)
            .queryParam("name", "World")
            .when()
            .post("/chain")
            .then()
            .statusCode(200).extract().asString();

    String[] greetings = result.split(" ");
    assertEquals(4, greetings.length);
    assertEquals("World", greetings[3]);

  }

  @Test
  void fanOutFanInTest() throws InterruptedException {
    String[] greetings = given().contentType(ContentType.JSON)
            .queryParam("cities", new String[]{"Amsterdam","London","New York"})
            .when()
            .post("/fanout-fanin")
            .then()
            .statusCode(200).extract().as(String[].class);

    assertEquals(3, greetings.length);
    assertTrue(greetings[0].contains("Amsterdam"));
    assertTrue(greetings[1].contains("London"));
    assertTrue(greetings[2].contains("New York"));




  }

  @Test
  void monitorTest() {
    String result = given().contentType(ContentType.JSON)
            .queryParam("counter", 0)
            .when()
            .post("/monitor")
            .then()
            .statusCode(200).extract().asString();

    assertEquals("Done", result);


  }

  @Test
  void externalInteractionApproveTest() throws InterruptedException {
    String instanceId = given().contentType(ContentType.JSON)
            .when()
            .post("/external")
            .then()
            .statusCode(200).extract().asString();


    //Wait for the workflow to be created
    TimeUnit.SECONDS.sleep(1);

    //Send approval event
    String approved = given().contentType(ContentType.JSON)
            .queryParam("instanceId", instanceId)
            .queryParam("approve", true)
            .when()
            .post("/external/event")
            .then()
            .statusCode(200).extract().asString();

    assertEquals("Approved", approved);
  }

  @Test
  void externalInteractionRejectTest() throws InterruptedException {
    String instanceId = given().contentType(ContentType.JSON)
            .when()
            .post("/external")
            .then()
            .statusCode(200).extract().asString();


    //Wait for the workflow to be created
    TimeUnit.SECONDS.sleep(1);

    //Send approval event
    String approved = given().contentType(ContentType.JSON)
            .queryParam("instanceId", instanceId)
            .queryParam("approve", false)
            .when()
            .post("/external/event")
            .then()
            .statusCode(200).extract().asString();

    assertEquals("Rejected", approved);
  }

  @Test
  void externalInteractionTimeoutTest() throws InterruptedException {
    String instanceId = given().contentType(ContentType.JSON)
            .when()
            .post("/external")
            .then()
            .statusCode(200).extract().asString();


    await().atMost(Duration.ofSeconds(35))
            .pollDelay(500, TimeUnit.MILLISECONDS)
            .pollInterval(500, TimeUnit.MILLISECONDS)
            .until(() ->  (
                    given().contentType(ContentType.JSON)
                            .queryParam("instanceId", instanceId)
                            .when()
                            .post("/external/status")
                            .then()
                            .statusCode(200).extract().asString().equals("COMPLETED")
                    ));


    String output = given().contentType(ContentType.JSON)
            .queryParam("instanceId", instanceId)
            .when()
            .post("/external/output")
            .then()
            .statusCode(200).extract().asString();

    assertEquals("Timed out", output);


  }
}
