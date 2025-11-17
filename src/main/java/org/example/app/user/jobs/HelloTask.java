package org.example.app.user.jobs;

import io.quarkus.logging.Log;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import org.example.app.quartz.Task;
import org.example.app.quartz.TaskContext;
import org.example.app.quartz.TaskNamed;
import org.jetbrains.annotations.NotNull;

@ApplicationScoped
@TaskNamed("hello-task")
public class HelloTask implements Task {
    @Override
    public Uni<Void> run(@NotNull TaskContext context) {
        Log.infof("[hello-task] run, traceId=%s]", context.getTraceId());
        return Uni.createFrom().voidItem();
    }

    @Override
    public Uni<Void> cancel(TaskContext context) {
        return Uni.createFrom().voidItem();
    }
}
