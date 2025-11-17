package org.example.app.quartz;

import io.quarkus.hibernate.reactive.panache.Panache;
import io.quarkus.logging.Log;
import io.quarkus.scheduler.Scheduled;
import io.smallrye.common.annotation.NonBlocking;
import io.smallrye.mutiny.Multi;
import io.smallrye.mutiny.Uni;
import io.smallrye.mutiny.unchecked.Unchecked;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Any;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import org.example.app.quartz.domain.JobTask;
import org.example.app.quartz.exception.QuartzOperation;
import org.example.app.quartz.jobs.TaskDatabaseBacked;
import org.example.app.quartz.repo.JobTaskRepository;
import org.quartz.*;

import static org.quartz.JobBuilder.newJob;
import static org.quartz.TriggerBuilder.newTrigger;

@ApplicationScoped
public class QuartzReconciler {

    @Inject
    Scheduler scheduler;
    @Inject
    JobTaskRepository jobTaskRepository;
    @Inject
    @Any
    Instance<Task> taskInstance;

    @NonBlocking
    @Scheduled(
            every = "15s",
            delayed = "3s",
            concurrentExecution = Scheduled.ConcurrentExecution.SKIP
    )
    void reconcileTick() {
        Panache.withSession(() ->
                        jobTaskRepository.findEnabled()
                                .onItem().transformToMulti(list -> Multi.createFrom().iterable(list))
                                .onItem().transformToUniAndConcatenate(this::upsertJob)
                                .collect().last()
                                .replaceWithVoid()
                )
                .subscribe()
                .with(
                        v -> Log.debug("Reconcile ok"),
                        err -> Log.error("Reconcile failed", err)
                );
    }

    private Uni<Void> upsertJob(JobTask t) {
        return Uni.createFrom().item(Unchecked.supplier(() -> {
            try {
                String jobId = "job-" + t.taskKey;
                String trgId = "trigger-" + t.taskKey;

                JobDetail job = newJob(TaskDatabaseBacked.class)
                        .withIdentity(jobId)
                        .usingJobData("taskKey", t.taskKey)
                        .build();

                CronScheduleBuilder cron = CronScheduleBuilder.cronSchedule(t.cronExpression);
                cron = "FireAndProceed".equalsIgnoreCase(t.misfirePolicy)
                        ? cron.withMisfireHandlingInstructionFireAndProceed()
                        : cron.withMisfireHandlingInstructionDoNothing();

                Trigger trigger = newTrigger()
                        .withIdentity(trgId)
                        .withSchedule(cron)
                        .build();

                if (scheduler.checkExists(job.getKey())) {
                    scheduler.rescheduleJob(TriggerKey.triggerKey(trgId), trigger);
                } else {
                    scheduler.scheduleJob(job, trigger);
                }
            } catch (SchedulerException e) {
                throw new QuartzOperation("scheduling failed", e);
            }
            return null;
        })).replaceWithVoid();
    }
}
