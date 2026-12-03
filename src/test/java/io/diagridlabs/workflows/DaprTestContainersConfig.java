/*
 * Copyright 2025 The Dapr Authors
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *     http://www.apache.org/licenses/LICENSE-2.0
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
limitations under the License.
*/

package io.diagridlabs.workflows;

import io.dapr.testcontainers.*;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.utility.DockerImageName;

import java.util.Collections;

@TestConfiguration()
public class DaprTestContainersConfig {

  // Dapr runtime image tag. CI passes DAPR_IMAGE_TAG; the default is the version in the README.
  private static final String DAPR_TAG = System.getenv().getOrDefault("DAPR_IMAGE_TAG", "1.19.2");

  @Bean
  @ServiceConnection
  public DaprContainer daprContainer() {

    return new DaprContainer(DockerImageName.parse("daprio/daprd:" + DAPR_TAG)
            .asCompatibleSubstituteFor(DaprContainerConstants.DAPR_RUNTIME_IMAGE_TAG))
            .withPlacementImage(DockerImageName.parse("daprio/placement:" + DAPR_TAG)
                    .asCompatibleSubstituteFor(DaprContainerConstants.DAPR_PLACEMENT_IMAGE_TAG))
            .withSchedulerImage(DockerImageName.parse("daprio/scheduler:" + DAPR_TAG)
                    .asCompatibleSubstituteFor(DaprContainerConstants.DAPR_SCHEDULER_IMAGE_TAG))
            .withAppName("workflows")
            .withComponent(new Component("kvstore", "state.in-memory", "v1",
                    Collections.singletonMap("actorStateStore", "true")))
            .withAppPort(8080)
            .withAppHealthCheckPath("/actuator/health")
            .withAppChannelAddress("host.testcontainers.internal");
  }
}
