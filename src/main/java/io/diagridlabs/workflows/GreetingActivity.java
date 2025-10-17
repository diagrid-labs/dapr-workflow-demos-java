package io.diagridlabs.workflows;

import io.dapr.workflows.WorkflowActivity;
import io.dapr.workflows.WorkflowActivityContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Random;

@Component
public class GreetingActivity implements WorkflowActivity {
  private final Logger logger = LoggerFactory.getLogger(GreetingActivity.class);
  private final String[] greetings = {"Hello","Hi","Hey","Hola","Bonjour","Ciao","GutenTag","Konnichiwa"};

  @Override
  public Object run(WorkflowActivityContext ctx) {
    String name = ctx.getInput(String.class);
    String greeting = greetings[new Random().nextInt(greetings.length)] + " " + name;
    logger.info("Greeting Activity executed with result: {}", greeting);
    return greeting;
  }
}
