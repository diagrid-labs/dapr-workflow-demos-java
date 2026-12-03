package io.diagridlabs.workflows;

import io.dapr.workflows.WorkflowActivityContext;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Characterizes the output of GreetingActivity: "&lt;greeting&gt; &lt;input&gt;" with a fixed greeting set. */
class GreetingActivityTest {

  static final List<String> GREETINGS =
      List.of("Hello", "Hi", "Hey", "Hola", "Bonjour", "Ciao", "GutenTag", "Konnichiwa");

  @Test
  void prependsOneKnownGreetingToTheInput() {
    WorkflowActivityContext ctx = mock(WorkflowActivityContext.class);
    when(ctx.getInput(String.class)).thenReturn("Amsterdam");

    for (int i = 0; i < 50; i++) {
      Object result = new GreetingActivity().run(ctx);
      assertTrue(result instanceof String);
      String[] parts = ((String) result).split(" ", 2);
      assertEquals(2, parts.length);
      assertTrue(GREETINGS.contains(parts[0]), "unexpected greeting: " + parts[0]);
      assertEquals("Amsterdam", parts[1]);
    }
  }

  @Test
  void chainedInputKeepsPreviousGreeting() {
    WorkflowActivityContext ctx = mock(WorkflowActivityContext.class);
    when(ctx.getInput(String.class)).thenReturn("Hola World");

    String result = (String) new GreetingActivity().run(ctx);
    assertTrue(result.endsWith(" Hola World"));
  }
}
