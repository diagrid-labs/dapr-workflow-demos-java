package io.diagridlabs.workflows;

import io.dapr.workflows.client.DaprWorkflowClient;
import io.dapr.workflows.client.WorkflowInstanceStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.util.concurrent.TimeoutException;

@RestController
public class WorkflowsRestController {

  private final Logger logger = LoggerFactory.getLogger(WorkflowsRestController.class);

  @Autowired
  private DaprWorkflowClient daprWorkflowClient;

  @PostMapping("chain")
  public String chain(@RequestParam("name") String name) throws TimeoutException {

    logger.info("Starting chain workflow");
    String instanceId = daprWorkflowClient.scheduleNewWorkflow(ChainWorkflow.class, name);

    WorkflowInstanceStatus instanceState = daprWorkflowClient.waitForInstanceCompletion(instanceId,
            Duration.ofSeconds(3), true);

    if (instanceState != null) {
      logger.info("Workflow Status: {}", instanceState.getRuntimeStatus().name());
      return instanceState.readOutputAs(String.class);
    }
    return null;
  }

  @PostMapping("fanout-fanin")
  public String[] fanOutFanIn(@RequestParam("cities") String[] cities) throws TimeoutException {

    logger.info("Starting fan-out/fan-in workflow");
    String instanceId = daprWorkflowClient.scheduleNewWorkflow(FanOutFanInWorkflow.class, cities);

    WorkflowInstanceStatus instanceState = daprWorkflowClient.waitForInstanceCompletion(instanceId,
            Duration.ofSeconds(3), true);

    if (instanceState != null) {
      logger.info("Workflow Status: {}", instanceState.getRuntimeStatus().name());
      return instanceState.readOutputAs(String[].class);
    }
    return null;
  }

  @PostMapping("monitor")
  public String monitor(@RequestParam("counter") int counter) throws TimeoutException {

    logger.info("Starting monitor workflow");
    String instanceId = daprWorkflowClient.scheduleNewWorkflow(MonitorWorkflow.class, counter);

    WorkflowInstanceStatus instanceState = daprWorkflowClient.waitForInstanceCompletion(instanceId,
            Duration.ofSeconds(20), true);

    if (instanceState != null) {
      logger.info("Workflow Status: {}", instanceState.getRuntimeStatus().name());
      return instanceState.readOutputAs(String.class);
    }
    return null;
  }

  @PostMapping("external")
  public String external() {

    logger.info("Starting external workflow");
    String instanceId = daprWorkflowClient.scheduleNewWorkflow(ExternalInteractionWorkflow.class);

    WorkflowInstanceStatus instanceState = daprWorkflowClient.getInstanceState(instanceId, false);

    if (instanceState != null) {
      logger.info("Workflow Status: {}", instanceState.getRuntimeStatus().name());
    }
    return instanceId;
  }

  @PostMapping("external/event")
  public String raiseEvent(@RequestParam("instanceId") String instanceId,
                           @RequestParam("approve") boolean approve) throws TimeoutException {

    logger.info("Raising Event to instance: {}", instanceId);
    daprWorkflowClient.raiseEvent(instanceId, "approval-event",
            new ExternalInteractionWorkflow.ApprovalEvent(approve));

    WorkflowInstanceStatus instanceState = daprWorkflowClient.waitForInstanceCompletion(instanceId,
            Duration.ofSeconds(20), true);

    if (instanceState != null) {
      logger.info("Workflow Status: {}", instanceState.getRuntimeStatus().name());
      return instanceState.readOutputAs(String.class);
    }
    return null;
  }

  @PostMapping("external/status")
  public String status(@RequestParam("instanceId") String instanceId) throws TimeoutException {

    logger.info("Request Workflow Status: {}", instanceId);

    WorkflowInstanceStatus instanceState = daprWorkflowClient.getInstanceState(instanceId, false);

    if (instanceState != null) {
      logger.info("Workflow Status: {}", instanceState.getRuntimeStatus().name());
      return instanceState.getRuntimeStatus().name();
    }
    return "N/A";
  }

  @PostMapping("external/output")
  public String output(@RequestParam("instanceId") String instanceId) {

    logger.info("Request Workflow Output: {}", instanceId);

    WorkflowInstanceStatus instanceState = daprWorkflowClient.getInstanceState(instanceId, true);

    if (instanceState != null) {
      logger.info("Workflow Status: {}", instanceState.getRuntimeStatus().name());
      return instanceState.readOutputAs(String.class);
    }
    return "N/A";
  }
}
