package com.jacoborodicio;

import io.quarkus.grpc.GrpcService;

import io.smallrye.mutiny.Multi;

import java.time.Duration;
import java.time.Instant;

@GrpcService
public class MonitoringService implements Monitoring {

    @Override
    public Multi<MonitoringResponse> startMonitoring(MonitoringRequest request) {
        int interval = request.getInterval() > 0 ? request.getInterval() : 1;

        return Multi.createFrom().ticks().every(Duration.ofSeconds(interval))
                .map(tick -> MonitoringResponse.newBuilder()
                        .setCpuUsage((float) (Math.random() * 100))
                        .setTimestamp(Instant.now().toString())
                        .build());
    }

}
