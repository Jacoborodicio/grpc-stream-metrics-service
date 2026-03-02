package com.jacoborodicio;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.time.Duration;
import java.util.List;

import io.quarkus.grpc.GrpcClient;
import io.quarkus.test.junit.QuarkusTest;

import org.junit.jupiter.api.Test;

@QuarkusTest
class MonitoringGprServiceTest {
    @GrpcClient
    Monitoring monitoring;

    @Test
    void testMonitoring() {
        List<MonitoringResponse> responses = monitoring
                .startMonitoring(MonitoringRequest.newBuilder().setInterval(1).build())
                .select().first(3)
                .collect().asList()
                .await().atMost(Duration.ofSeconds(10));

        assertFalse(responses.isEmpty());
        assertNotNull(responses.get(0).getTimestamp());
    }

}
