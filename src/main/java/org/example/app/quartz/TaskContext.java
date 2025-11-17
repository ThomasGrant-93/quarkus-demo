package org.example.app.quartz;

import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.UnmodifiableView;
import org.quartz.JobExecutionContext;

import java.time.Instant;
import java.util.*;

public final class TaskContext {
    private final String traceId;
    private final JobExecutionContext ctx;
    private final Map<String, Object> quartz;
    private final Instant startedAt;
    private final Map<String, Object> attributes;

    public TaskContext(
            @NotNull JobExecutionContext ctx,
            Map<String, Object> context,
            Map<String, Object> attributes
    ) {
        this.traceId = Optional
                .ofNullable((String) ctx.getMergedJobDataMap().get("traceId"))
                .orElse(UUID.randomUUID().toString());
        this.ctx = ctx;
        this.quartz = new HashMap<>(context);
        this.startedAt = Instant.now();
        this.attributes = Objects.requireNonNullElse(attributes, Map.of());
    }

    public String getTraceId() {
        return traceId;
    }

    public JobExecutionContext getContext() {
        return ctx;
    }

    @Contract(pure = true)
    public @NotNull @UnmodifiableView Map<String, Object> getQuartz() {
        return Collections.unmodifiableMap(quartz);
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    @SuppressWarnings("unchecked")
    public <T> T getAttribute(String key) {
        return (T) attributes.get(key);
    }
}
