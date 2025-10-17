package io.diagridlabs.workflows;

import io.dapr.workflows.Workflow;
import io.dapr.workflows.WorkflowStub;
import org.springframework.stereotype.Component;

@Component
public class ChainWorkflow implements Workflow {
  @Override
  public WorkflowStub create() {

    return ctx -> {
      String input = ctx.getInput(String.class);
      String g1 = ctx
              .callActivity(GreetingActivity.class.getName(), input, String.class)
              .await();
      String g2 = ctx
              .callActivity(GreetingActivity.class.getName(), g1, String.class)
              .await();
      String g3 = ctx
              .callActivity(GreetingActivity.class.getName(), g2, String.class)
              .await();
      ctx.complete(g3);

    };
  }
}
