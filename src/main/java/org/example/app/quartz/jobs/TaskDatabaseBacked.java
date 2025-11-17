package org.example.app.quartz.jobs;

import io.quarkus.hibernate.reactive.panache.Panache;
import io.quarkus.logging.Log;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.inject.Instance;
import jakarta.enterprise.inject.spi.CDI;
import jakarta.inject.Inject;
import org.example.app.quartz.Task;
import org.example.app.quartz.TaskContext;
import org.example.app.quartz.TaskNamed;
import org.example.app.quartz.domain.JobRun;
import org.example.app.quartz.domain.JobStatus;
import org.example.app.quartz.repo.JobRunRepository;
import org.example.app.quartz.repo.JobTaskRepository;
import org.jboss.logging.MDC;
import org.jetbrains.annotations.NotNull;
import org.quartz.JobExecutionContext;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.Map;

public class TaskDatabaseBacked extends AbstractReactiveJob {

    @Inject
    JobRunRepository runRepository;
    @Inject
    JobTaskRepository taskRepository;

    private String taskKey(@NotNull JobExecutionContext context) {
        return context.getMergedJobDataMap().getString("taskKey");
    }

    @Override
    protected String lockName(JobExecutionContext context) {
        return "job:" + taskKey(context);
    }

    @Override
    protected Duration lockDuration() {
        return Duration.ofMinutes(10);
    }

    @Override
    protected Uni<Void> runReactive(@NotNull TaskContext ctx) {
        final String key = taskKey(ctx.getContext());

        JobRun run = new JobRun();
        run.taskKey = key;
        run.traceId = ctx.getTraceId();
        run.status = JobStatus.RUNNING;
        run.startedAt = OffsetDateTime.now();

        final long t0 = System.currentTimeMillis();

        MDC.put("traceId", ctx.getTraceId());
        MDC.put("taskKey", key);

        return Panache.withTransaction(() ->
                runRepository.persist(run)
                        .flatMap(ignored -> taskRepository.findByKey(key))
                        .flatMap(task -> {
                            if (task == null || !task.enabled) {
                                run.status = JobStatus.SKIPPED;
                                run.message = "task not found or disabled";
                                run.finishedAt = OffsetDateTime.now();
                                run.duration = System.currentTimeMillis() - t0;
                                return runRepository.persist(run).replaceWithVoid();
                            }

                            Instance<Task> instance = CDI.current().select(Task.class, TaskNamed.Literal.of(task.beanName));
                            if (instance.isUnsatisfied()) {
                                run.status = JobStatus.FAILED;
                                run.message = "No CDI bean named '" + task.beanName + "'";
                                run.finishedAt = OffsetDateTime.now();
                                run.duration = System.currentTimeMillis() - t0;
                                return runRepository.persist(run).replaceWithVoid();
                            }

                            Task bean = instance.get();
                            Log.infof("[task=%s] business logic start", key);

                            return bean.run(new TaskContext(ctx.getContext(), ctx.getQuartz(), Map.of("taskKey", key)))
                                    .onItem().invoke(() -> {
                                        run.status = JobStatus.SUCCESS;
                                        run.finishedAt = OffsetDateTime.now();
                                        run.duration = System.currentTimeMillis() - t0;
                                        Log.infof("[task=%s] business logic finished", key);
                                    })
                                    .onFailure().invoke(err -> {
                                        run.status = JobStatus.FAILED;
                                        run.message = err.toString();
                                        run.finishedAt = OffsetDateTime.now();
                                        run.duration = System.currentTimeMillis() - t0;
                                        Log.errorf(err, "[task=%s] failed", key);
                                    })
                                    .call(() -> runRepository.persist(run).replaceWithVoid())
                                    .replaceWithVoid();
                        })
        ).eventually(() -> {
            MDC.remove("traceId");
            MDC.remove("taskKey");
            return Uni.createFrom().voidItem();
        });
    }
}
