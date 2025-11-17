package org.example.app.quartz;

import io.smallrye.mutiny.Uni;

public interface Task {
    Uni<Void> run(TaskContext context);

    Uni<Void> cancel(TaskContext context);
}
