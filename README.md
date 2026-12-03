# Dapr Workflows and Spring Boot Applications Demos

Demos applications that use the Dapr Workflow building block.

**Read the blog posts:**

- [Dapr for Spring Boot Developers](https://www.diagrid.io/blog/dapr-for-spring-boot)
- [An in-depth guide to Dapr workflow patterns in Spring Boot]()


## Prerequisites

1. Java 21 or newer. Check with `java -version`. The build stops with a clear message on an older JDK. The project includes the Maven Wrapper, `./mvnw`.
2. Docker. The app starts its Dapr sidecar in containers.
3. Dapr CLI 1.19.2. If you have an older Dapr, reinstall it:
   ```
   dapr uninstall --all
   dapr init --runtime-version 1.19.2
   dapr --version
   ```
4. A REST client, such as [cURL](https://curl.se/), or [httpie](https://httpie.io/)

## Run the app

Start the app. It starts the Dapr sidecar (daprd, placement and scheduler) in containers for you:

```
./mvnw spring-boot:test-run
```

The app listens on `http://localhost:8080`. Each sample below has a matching endpoint:

```
curl -X POST "http://localhost:8080/chain?name=World"
curl -X POST "http://localhost:8080/fanout-fanin?cities=Amsterdam&cities=London&cities=New%20York"
curl -X POST "http://localhost:8080/monitor?counter=0"
curl -X POST "http://localhost:8080/external"
curl -X POST "http://localhost:8080/external/event?instanceId=<instance-id>&approve=true"
```


## Chaining workflow sample

The Chaining Workflow sample is a workflow that chains three activities of the same type `GreetingActivity`, each prepending a random greeting to the input. The output of the activity is used as an input for the next activity in the chain.

```mermaid
graph TB
    A[Start]
    B1[GreetingActivity]
    B2[GreetingActivity]
    B3[GreetingActivity]
    C[End]
    A -->|"input: {name}"| B1 -->|"output/input: {greeting1} {name}"| B2
    B2 -->|"output/input: {greeting2} {greeting1} {name}"| B3
    B3 -->|"output: {greeting3} {greeting2} {greeting1} {name}"| C
```

## Fan-out / Fan-in workflow sample

The Fan-out / Fan-in Workflow sample is a workflow that fans out and schedules an activity (`GreetingActivity`) for each element in the input array and waits until all of the activities are completed. The output of the workflow is an array of greetings.

```mermaid
graph TB
    A[Start]
    A1([for each name in names])
    B1[GreetingActivity]
    B2[GreetingActivity]
    B3[GreetingActivity]
    C([Task.WhenAll])
    D[End]
    A --> |"input: [{name1}, {name2}, {name3}]"| A1
    A1 -->|"input: {name1}"| B1 -->|"output: {greeting1} {name1}"| C
    A1 -->|"input: {name2}"| B2 -->|"output: {greeting2} {name2}"| C
    A1 -->|"input: {name3}"| B3 -->|"output: {greeting3} {name3}"| C
    C -->|"output: [{greeting1} {name1}, {greeting2} {name2}, {greeting3} {name3}]"| D
```

## Monitor workflow sample

The Monitor sample is a workflow with a numeric input (counter) and restarts the workflow (with an updated counter) until the counter reaches 10. The workflow diagram is as follows:

```mermaid
graph TB
    A[Start]
    B[GreetingActivity]
    C{counter < 10}
    D[End]
    A --> |"input: {counter}"| B
    B -->|"output: {greeting} {counter}"| C
    C --> |"[Yes] {counter+=1}"| A
    C -->|"[No] output: {greeting} 10"| D
```

## External interaction workflow sample

The External interaction sample is a workflow that will wait with execution of the workflow until an external event has been received or the timeout has expired.

```mermaid
graph TB
    A[Start]
    B([WaitForExternalEventAsync])
    C{IsApproved}
    D[GreetingActivity]
    F[ExternalEvent]
    E[End]
    A --> B
    F --> B
    B --> C
    C -->|"[Yes]"| D
    C -->|"[No / Timeout]"| E
    D --> E
```

## Inspect the workflows with the Dapr Dev Dashboard

The [Dapr Dev Dashboard](https://github.com/diagridio/dev-dashboard) is a local dev tool that shows the Dapr apps running on your machine. Look at the workflows you started in the last step, their activities and their inputs and outputs.

Install it on macOS or Linux:

```sh
curl -sSL https://raw.githubusercontent.com/diagridio/dev-dashboard/main/scripts/install.sh | sh
```

Or on Windows (PowerShell):

```powershell
iwr -useb https://raw.githubusercontent.com/diagridio/dev-dashboard/main/scripts/install.ps1 | iex
```

Start it while the app is running:

```sh
diagrid-dev-dashboard
```

It opens your browser at `http://localhost:9090`. If another process already uses port 9090, start it on another port with `diagrid-dev-dashboard --port <port>`.

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="https://raw.githubusercontent.com/diagridio/dev-dashboard/main/docs/images/workflow-overview-dark.png">
  <img alt="Dapr Dev Dashboard: workflow overview" src="https://raw.githubusercontent.com/diagridio/dev-dashboard/main/docs/images/workflow-overview-light.png">
</picture>

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="https://raw.githubusercontent.com/diagridio/dev-dashboard/main/docs/images/workflow-detail-dark.png">
  <img alt="Dapr Dev Dashboard: workflow detail" src="https://raw.githubusercontent.com/diagridio/dev-dashboard/main/docs/images/workflow-detail-light.png">
</picture>

## Resources

1. [Dapr Workflow overview](https://docs.dapr.io/developing-applications/building-blocks/workflow/workflow-overview/).


## More information
Any questions or comments about this sample? Join the Dapr discord and post a message the #workflow channel. Have you made something with Dapr? Post a message in the #show-and-tell channel, we love to see your creations!