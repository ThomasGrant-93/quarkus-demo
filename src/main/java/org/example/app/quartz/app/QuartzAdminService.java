package org.example.app.quartz.app;

import io.smallrye.mutiny.Uni;
import io.smallrye.mutiny.unchecked.Unchecked;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.example.app.quartz.exception.QuartzOperation;
import org.example.app.quartz.jobs.TaskDatabaseBacked;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.quartz.*;
import org.quartz.impl.matchers.GroupMatcher;

import java.util.Date;
import java.util.Optional;

import static org.quartz.JobBuilder.newJob;
import static org.quartz.JobKey.jobKey;
import static org.quartz.TriggerBuilder.newTrigger;
import static org.quartz.TriggerKey.triggerKey;

@ApplicationScoped
public class QuartzAdminService {
    @Inject
    Scheduler scheduler;

    private static final String JOB_PREFIX = "job-";
    private static final String TRIGGER_PREFIX = "trigger-";
    private static final String GROUP = Scheduler.DEFAULT_GROUP;

    @Contract(value = "_ -> new", pure = true)
    private @NotNull JobKey getJobKey(String taskKey) {
        return new JobKey(JOB_PREFIX + taskKey, GROUP);
    }

    @Contract(value = "_ -> new", pure = true)
    private @NotNull TriggerKey getTriggerKey(String taskKey) {
        return new TriggerKey(TRIGGER_PREFIX + taskKey, GROUP);
    }

    public Uni<Boolean> exists(String taskKey) throws SchedulerException {
        return Uni.createFrom().item(scheduler.checkExists(getJobKey(taskKey)));
    }

    public Uni<Void> unschedule(String taskKey) {
        return Uni.createFrom().item(Unchecked.supplier(() -> {
                    boolean removed;
                    try {
                        removed = scheduler.unscheduleJob(getTriggerKey(taskKey));
                    } catch (SchedulerException e) {
                        throw new QuartzOperation("unschedule job error", e);
                    }
                    if (removed) {
                        scheduler.deleteJob(getJobKey(taskKey));
                    }
                    return null;
                })
        ).replaceWithVoid();
    }

    public Uni<Date> scheduleOrReschedule(String taskKey, String cronExpression, String misfirePolicy) {
        return Uni.createFrom().item(Unchecked.supplier(() -> {
            JobDetail job = newJob(TaskDatabaseBacked.class)
                    .withIdentity(jobKey(taskKey))
                    .usingJobData("taskKey", taskKey)
                    .build();
            CronScheduleBuilder cron = CronScheduleBuilder.cronSchedule(cronExpression);
            if ("FireAndProceed".equalsIgnoreCase(misfirePolicy)) {
                cron = cron.withMisfireHandlingInstructionFireAndProceed();
            } else {
                cron = cron.withMisfireHandlingInstructionDoNothing();
            }

            Trigger trigger = newTrigger()
                    .withIdentity(triggerKey(taskKey))
                    .withSchedule(cron)
                    .build();

            try {
                if (scheduler.checkExists(job.getKey())) {
                    scheduler.deleteJob(job.getKey());
                }
            } catch (SchedulerException e) {
                throw new QuartzOperation("schedule or recreate failed", e);
            }
            return scheduler.scheduleJob(job, trigger);
        }));
    }

    public Uni<Void> pause(String taskKey) {
        return Uni.createFrom().item(Unchecked.supplier(() ->
                {
                    try {
                        scheduler.pauseJob(jobKey(taskKey));
                    } catch (SchedulerException e) {
                        throw new QuartzOperation("pause failed", e);
                    }
                    return null;
                })
        ).replaceWithVoid();
    }

    public Uni<Void> resume(String taskKey) {
        return Uni.createFrom().item(Unchecked.supplier(() -> {
            try {
                scheduler.resumeJob(jobKey(taskKey));
            } catch (SchedulerException e) {
                throw new QuartzOperation("resume failed", e);
            }
            return null;
        })).replaceWithVoid();
    }

    public Uni<Date> triggerNow(String taskKey) {
        return Uni.createFrom().item(Unchecked.supplier(() -> {
            JobKey jk = jobKey(taskKey);
            try {
                if (!scheduler.checkExists(jk)) {
                    JobDetail job = newJob(TaskDatabaseBacked.class)
                            .withIdentity(jk)
                            .usingJobData("taskKey", taskKey)
                            .build();
                    scheduler.addJob(job, true);
                }
            } catch (SchedulerException e) {
                throw new QuartzOperation("trigger now failed", e);
            }
            scheduler.triggerJob(jk);
            return new Date();
        }));
    }

    public Uni<Optional<Trigger>> getTrigger(String taskKey) {
        return Uni.createFrom().item(Unchecked.supplier(() -> {
            try {
                return Optional.ofNullable(scheduler.getTrigger(triggerKey(taskKey)));
            } catch (SchedulerException e) {
                throw new QuartzOperation("fail to get trigger", e);
            }
        }));
    }

    public Uni<Void> pauseAllGroup() {
        return Uni.createFrom().item(Unchecked.supplier(() -> {
            try {
                scheduler.pauseJobs(GroupMatcher.jobGroupEquals(GROUP));
            } catch (SchedulerException e) {
                throw new QuartzOperation("fail to pause all groups", e);
            }
            return null;
        })).replaceWithVoid();
    }

    public Uni<Void> resumeAllGroup() {
        return Uni.createFrom().item(Unchecked.supplier(() -> {
            try {
                scheduler.resumeJobs(GroupMatcher.jobGroupEquals(GROUP));
            } catch (SchedulerException e) {
                throw new QuartzOperation("fail to resume all groups", e);
            }
            return null;
        })).replaceWithVoid();
    }
}
