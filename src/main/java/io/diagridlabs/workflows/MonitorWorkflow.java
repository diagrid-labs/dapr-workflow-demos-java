package io.diagridlabs.workflows;

import io.dapr.workflows.Workflow;
import io.dapr.workflows.WorkflowStub;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
public class MonitorWorkflow implements Workflow {
  @Override
  public WorkflowStub create() {
    return ctx -> {
      int counter = ctx.getInput(Integer.class);
      ctx.callActivity(GreetingActivity.class.getName(), String.valueOf(counter), String.class).await();
      if (counter < 10) {
        ctx.createTimer(Duration.ofSeconds(1)).await();
        ctx.continueAsNew(counter + 1);
        return;
      }
      ctx.complete("Done");
    };
  }
}

