package org.example.app.quartz.dto;

import jakarta.json.bind.annotation.JsonbCreator;
import jakarta.json.bind.annotation.JsonbProperty;

import java.time.Instant;

public final class Task {
    private String taskKey;
    private String beanName;
    private String cronExpression;
    private String misfirePolicy;
    private Boolean enabled;
    private String state;
    private Instant nextFireAt;
    private Instant previousFireAt;

    public Task() {
    }

    @JsonbCreator
    public Task(
            @JsonbProperty("taskKey") String taskKey,
            @JsonbProperty("beanName") String beanName,
            @JsonbProperty("cronExpression") String cronExpression,
            @JsonbProperty("misfirePolicy") String misfirePolicy,
            @JsonbProperty("enabled") Boolean enabled,
            @JsonbProperty("state") String state,
            @JsonbProperty("nextFireAt") Instant nextFireAt,
            @JsonbProperty("previousFireAt") Instant previousFireAt
    ) {
        this.taskKey = taskKey;
        this.beanName = beanName;
        this.cronExpression = cronExpression;
        this.misfirePolicy = misfirePolicy;
        this.enabled = enabled;
        this.state = state;
        this.nextFireAt = nextFireAt;
        this.previousFireAt = previousFireAt;
    }

    public String getTaskKey() {
        return taskKey;
    }

    public String getBeanName() {
        return beanName;
    }

    public String getCronExpression() {
        return cronExpression;
    }

    public String getMisfirePolicy() {
        return misfirePolicy;
    }

    public Boolean getEnabled() {
        return enabled;
    }

    public String getState() {
        return state;
    }

    public Instant getNextFireAt() {
        return nextFireAt;
    }

    public Instant getPreviousFireAt() {
        return previousFireAt;
    }

    public void setTaskKey(String taskKey) {
        this.taskKey = taskKey;
    }

    public void setBeanName(String beanName) {
        this.beanName = beanName;
    }

    public void setCronExpression(String cronExpression) {
        this.cronExpression = cronExpression;
    }

    public void setMisfirePolicy(String misfirePolicy) {
        this.misfirePolicy = misfirePolicy;
    }

    public void setEnabled(Boolean enabled) {
        this.enabled = enabled;
    }

    public void setState(String state) {
        this.state = state;
    }

    public void setNextFireAt(Instant nextFireAt) {
        this.nextFireAt = nextFireAt;
    }

    public void setPreviousFireAt(Instant previousFireAt) {
        this.previousFireAt = previousFireAt;
    }
}
