package org.example.app.quartz.jobs;

import io.quarkus.logging.Log;
import io.quarkus.vertx.core.runtime.context.VertxContextSafetyToggle;
import io.smallrye.mutiny.Uni;
import io.vertx.core.Vertx;
import io.vertx.core.impl.ContextInternal;
import jakarta.inject.Inject;
import org.example.app.quartz.TaskContext;
import org.example.app.quartz.app.LockService;
import org.jboss.logging.MDC;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

public abstract class AbstractReactiveJob implements Job {

    @Inject
    LockService lockService;
    @Inject
    Vertx vertx;

    protected String lockName(JobExecutionContext context) {
        return getClass().getSimpleName();
    }

    protected long await() {
        return 60;
    }

    protected Duration lockDuration() {
        return Duration.ofMinutes(10);
    }

    protected Map<String, Object> attributes(JobExecutionContext context) {
        return Map.of();
    }

    protected abstract Uni<Void> runReactive(TaskContext context);

    @Override
    public void execute(JobExecutionContext context) throws JobExecutionException {
        final CountDownLatch latch = new CountDownLatch(1);
        final AtomicReference<Throwable> errorRef = new AtomicReference<>();

        final TaskContext taskCtx = new TaskContext(context, Map.of(), attributes(context));
        final String traceId = taskCtx.getTraceId();
        final String lockKey = lockName(context);

        MDC.put("traceId", traceId);
        try {
            ContextInternal base = (ContextInternal) vertx.getOrCreateContext();
            ContextInternal duplicated = base.duplicate();

            VertxContextSafetyToggle.setContextSafe(duplicated, true);

            duplicated.runOnContext(v -> {
                lockService.acquireLock(lockKey, lockDuration())
                        .flatMap(token -> {
                            if (!token.acquired()) {
                                Log.infof("[%s] skip: lock is held", lockKey);
                                return Uni.createFrom().voidItem();
                            }

                            Log.infof("[%s] start, traceId=%s", lockKey, traceId);

                            return runReactive(taskCtx)
                                    .onItem().invoke(() -> Log.infof("[%s] done", lockKey))
                                    .onFailure().invoke(err -> Log.errorf(err, "[%s] failed", lockKey))
                                    .eventually(() -> lockService.releaseLock(token));
                        })
                        .subscribe().with(
                                ignored -> latch.countDown(),
                                err -> {
                                    errorRef.set(err);
                                    latch.countDown();
                                }
                        );
            });

            boolean ok = latch.await(await(), TimeUnit.SECONDS);
            if (!ok) throw new JobExecutionException("Job timed out after " + await() + "s");
            if (errorRef.get() != null) throw new JobExecutionException(errorRef.get());

        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
            throw new JobExecutionException(ie);
        } finally {
            MDC.remove("traceId");
        }
    }
}
