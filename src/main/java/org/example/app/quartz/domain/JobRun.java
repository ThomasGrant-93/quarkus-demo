package org.example.app.quartz.domain;

import io.quarkus.hibernate.reactive.panache.PanacheEntityBase;
import jakarta.persistence.*;

import java.time.OffsetDateTime;

@Entity
@Table(name = "job_runs")
public class JobRun extends PanacheEntityBase {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(name = "task_key", nullable = false, length = 128)
    public String taskKey;

    @Column(name = "trace_id", length = 64)
    public String traceId;

    @Column(name = "started_at", nullable = false)
    public OffsetDateTime startedAt = OffsetDateTime.now();

    @Column(name = "finished_at")
    public OffsetDateTime finishedAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    public JobStatus status = JobStatus.RUNNING;

    @Column(name = "duration")
    public Long duration;

    @Column(columnDefinition = "text")
    public String message;
}
