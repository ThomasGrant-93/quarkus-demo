package org.example.app.quartz.dto;

import jakarta.json.bind.annotation.JsonbCreator;
import jakarta.json.bind.annotation.JsonbProperty;
import org.example.app.quartz.domain.JobStatus;

import java.time.Instant;

public final class Run {
    private Long id;
    private String taskKey;
    private String traceId;
    private JobStatus status;
    private String message;
    private Instant startedAt;
    private Instant finishedAt;
    private Long durationMs;

    public Run() {
    }

    @JsonbCreator
    public Run(
            @JsonbProperty("id") Long id,
            @JsonbProperty("taskKey") String taskKey,
            @JsonbProperty("traceId") String traceId,
            @JsonbProperty("status") JobStatus status,
            @JsonbProperty("message") String message,
            @JsonbProperty("startedAt") Instant startedAt,
            @JsonbProperty("finishedAt") Instant finishedAt,
            @JsonbProperty("durationMs") Long durationMs
    ) {
        this.id = id;
        this.taskKey = taskKey;
        this.traceId = traceId;
        this.status = status;
        this.message = message;
        this.startedAt = startedAt;
        this.finishedAt = finishedAt;
        this.durationMs = durationMs;
    }

    public Long getId() {
        return id;
    }

    public String getTaskKey() {
        return taskKey;
    }

    public String getTraceId() {
        return traceId;
    }

    public JobStatus getStatus() {
        return status;
    }

    public String getMessage() {
        return message;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public Instant getFinishedAt() {
        return finishedAt;
    }

    public Long getDurationMs() {
        return durationMs;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setTaskKey(String taskKey) {
        this.taskKey = taskKey;
    }

    public void setTraceId(String traceId) {
        this.traceId = traceId;
    }

    public void setStatus(JobStatus status) {
        this.status = status;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public void setStartedAt(Instant startedAt) {
        this.startedAt = startedAt;
    }

    public void setFinishedAt(Instant finishedAt) {
        this.finishedAt = finishedAt;
    }

    public void setDurationMs(Long durationMs) {
        this.durationMs = durationMs;
    }
}
