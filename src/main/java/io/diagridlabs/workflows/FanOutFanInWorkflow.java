package io.diagridlabs.workflows;

import io.dapr.durabletask.Task;
import io.dapr.workflows.Workflow;
import io.dapr.workflows.WorkflowStub;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Component
public class FanOutFanInWorkflow implements Workflow {
  @Override
  public WorkflowStub create() {

    return ctx -> {
      List<String> names = Arrays.asList(ctx.getInput(String[].class));
      List<Task<String>> tasks = names.stream()
              .map(n -> ctx.callActivity(GreetingActivity.class.getName(), n, String.class))
              .collect(Collectors.toList());

      List<String> results = ctx.allOf(tasks).await();

      ctx.complete(results);

    };
  }
}

