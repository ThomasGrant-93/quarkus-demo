package org.example.app.quartz.web;

import io.smallrye.mutiny.Uni;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.example.app.quartz.app.QuartzAdminService;
import org.example.app.quartz.domain.JobRun;
import org.example.app.quartz.domain.JobTask;
import org.example.app.quartz.dto.Run;
import org.example.app.quartz.dto.Task;
import org.example.app.quartz.dto.TaskUpsertRequest;
import org.example.app.quartz.repo.JobRunRepository;
import org.example.app.quartz.repo.JobTaskRepository;
import org.jetbrains.annotations.NotNull;
import org.quartz.Trigger;

import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

@Path("/api/tasks")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class TaskResource {
    @Inject
    JobTaskRepository jobTaskRepository;
    @Inject
    JobRunRepository jobRunRepository;
    @Inject
    QuartzAdminService quartzAdminService;

    private static final DateTimeFormatter ISO = DateTimeFormatter.ISO_OFFSET_DATE_TIME;

    private @NotNull Task toDto(@NotNull JobTask jobTask, @NotNull Optional<Trigger> triggerOpt) {
        Task task = new Task();
        task.setTaskKey(jobTask.taskKey);
        task.setBeanName(jobTask.beanName);
        task.setCronExpression(jobTask.cronExpression);
        task.setMisfirePolicy(jobTask.misfirePolicy);
        task.setEnabled(jobTask.enabled);

        if (triggerOpt.isPresent()) {
            Trigger trigger = triggerOpt.get();
            task.setState("SCHEDULED");
            task.setNextFireAt(trigger.getNextFireTime() != null ? Instant.parse(trigger.getNextFireTime().toInstant().toString()) : null);
            task.setPreviousFireAt(trigger.getPreviousFireTime() != null ? Instant.parse(trigger.getPreviousFireTime().toInstant().toString()) : null);
        } else {
            task.setState("NONE");
            task.setNextFireAt(null);
            task.setPreviousFireAt(null);
        }
        return task;
    }

    private @NotNull Run toDto(@NotNull JobRun jobRun) {
        Run run = new Run();
        run.setId(jobRun.id);
        run.setTaskKey(jobRun.taskKey);
        run.setTraceId(jobRun.traceId);
        run.setStatus(jobRun.status);
        run.setMessage(jobRun.message);
        run.setStartedAt(jobRun.startedAt.toInstant());
        run.setFinishedAt(jobRun.finishedAt.toInstant());
        run.setDurationMs(jobRun.duration);
        return run;
    }


    @GET
    public Uni<List<Task>> list() {
        return jobTaskRepository.listAll()
                .flatMap(tasks -> {
                    List<Uni<Task>> unis = tasks.stream()
                            .map(task ->
                                    quartzAdminService
                                            .getTrigger(task.taskKey)
                                            .onItem()
                                            .transform(opt -> toDto(task, opt))
                            )
                            .toList();

                    return Uni.combine().all()
                            .unis(unis)
                            .with(results -> results.stream()
                                    .map(Task.class::cast)
                                    .toList()
                            );
                });
    }

    @GET
    @Path("/{key}")
    public Uni<Task> get(@PathParam("key") String key) {
        return jobTaskRepository.findByKey(key)
                .onItem().ifNull().failWith(() -> new NotFoundException("Task not found: " + key))
                .flatMap(t -> quartzAdminService.getTrigger(key).map(opt -> toDto(t, opt)));
    }

    @POST
    public Uni<Response> create(TaskUpsertRequest req) {
        if (req == null || req.taskKey == null || req.beanName == null || req.cronExpression == null) {
            throw new BadRequestException("taskKey, beanName, cronExpression are required");
        }
        JobTask task = new JobTask();
        task.taskKey = req.taskKey;
        task.beanName = req.beanName;
        task.cronExpression = req.cronExpression;
        task.misfirePolicy = req.misfirePolicy != null ? req.misfirePolicy : "DoNothing";
        task.enabled = req.enabled != null ? req.enabled : true;

        return jobTaskRepository
                .persist(task)
                .flatMap(saved -> {
                    if (saved.enabled) {
                        return quartzAdminService.scheduleOrReschedule(saved.taskKey, saved.cronExpression, saved.misfirePolicy)
                                .replaceWith(saved);
                    }
                    return Uni.createFrom().item(saved);
                })
                .flatMap(saved -> quartzAdminService.getTrigger(saved.taskKey).map(opt -> toDto(saved, opt)))
                .map(dto -> Response.status(Response.Status.CREATED).entity(dto).build());
    }

    @PUT
    @Path("/{key}")
    public Uni<Task> update(@PathParam("key") String key, TaskUpsertRequest req) {
        if (req == null) throw new BadRequestException("Body required");
        return jobTaskRepository.findByKey(key)
                .onItem().ifNull().failWith(() -> new NotFoundException("Task not found: " + key))
                .flatMap(task -> {
                    if (req.beanName != null) task.beanName = req.beanName;
                    if (req.cronExpression != null) task.cronExpression = req.cronExpression;
                    if (req.misfirePolicy != null) task.misfirePolicy = req.misfirePolicy;
                    if (req.enabled != null) task.enabled = req.enabled;

                    return jobTaskRepository
                            .persist(task)
                            .flatMap(saved -> {
                                if (saved.enabled && saved.cronExpression != null) {
                                    return quartzAdminService
                                            .scheduleOrReschedule(saved.taskKey, saved.cronExpression, saved.misfirePolicy)
                                            .replaceWith(saved);
                                } else {
                                    return quartzAdminService
                                            .unschedule(saved.taskKey)
                                            .replaceWith(saved);
                                }
                            })
                            .flatMap(saved ->
                                    quartzAdminService
                                            .getTrigger(saved.taskKey)
                                            .map(opt -> toDto(saved, opt))
                            );
                });
    }

    @DELETE
    @Path("/{key}")
    public Uni<Response> delete(@PathParam("key") String key) {
        return quartzAdminService.unschedule(key)
                .flatMap(v -> jobTaskRepository.delete("taskKey", key))
                .map(rows -> rows > 0 ? Response.noContent().build() : Response.status(Response.Status.NOT_FOUND).build());
    }

    @POST
    @Path("/{key}/trigger")
    public Uni<Response> trigger(@PathParam("key") String key) {
        return jobTaskRepository.findByKey(key)
                .onItem().ifNull().failWith(() -> new NotFoundException("Task not found: " + key))
                .flatMap(task -> quartzAdminService.triggerNow(task.taskKey))
                .map(date -> Response.accepted().build());
    }

    @POST
    @Path("/{key}/pause")
    public Uni<Task> pause(@PathParam("key") String key) {
        return jobTaskRepository.findByKey(key)
                .onItem().ifNull().failWith(() -> new NotFoundException("Task not found: " + key))
                .flatMap(task -> quartzAdminService.pause(task.taskKey).replaceWith(task))
                .flatMap(task -> quartzAdminService.getTrigger(task.taskKey).map(opt -> {
                    Task dto = toDto(task, opt);
                    dto.setState("PAUSED");
                    return dto;
                }));
    }

    @POST
    @Path("/{key}/resume")
    public Uni<Task> resume(@PathParam("key") String key) {
        return jobTaskRepository.findByKey(key)
                .onItem().ifNull().failWith(() -> new NotFoundException("Task not found: " + key))
                .flatMap(task -> quartzAdminService.resume(task.taskKey).replaceWith(task))
                .flatMap(task -> quartzAdminService.getTrigger(task.taskKey).map(opt -> toDto(task, opt)));
    }

    @GET
    @Path("/{key}/runs")
    public Uni<List<Run>> runs(
            @PathParam("key") String key,
            @QueryParam("limit") @DefaultValue("50") int limit
    ) {
        return jobRunRepository
                .find("taskKey = ?1 order by id desc", key)
                .page(0, Math.max(1, Math.min(200, limit)))
                .list()
                .onItem()
                .transform(list -> list.stream().map(this::toDto).toList());
    }

    @DELETE
    @Path("/{key}/runs")
    public Uni<Response> purgeRuns(@PathParam("key") String key) {
        return jobRunRepository
                .delete("taskKey", key)
                .map(rows -> Response.noContent().build());
    }
}
