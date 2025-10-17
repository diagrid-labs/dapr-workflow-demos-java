package io.diagridlabs.workflows;

import io.dapr.durabletask.TaskCanceledException;
import io.dapr.workflows.Workflow;
import io.dapr.workflows.WorkflowStub;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
public class ExternalInteractionWorkflow implements Workflow {
  public record ApprovalEvent(boolean isApproved) {}

  @Override
  public WorkflowStub create() {
    return ctx -> {
      try {
        ApprovalEvent ev = ctx.waitForExternalEvent("approval-event", Duration.ofSeconds(10), ApprovalEvent.class).await();
        ctx.complete(ev.isApproved() ? "Approved" : "Rejected");
      } catch (TaskCanceledException e) {
        ctx.complete("Timed out");
      }

    };
  }
}
