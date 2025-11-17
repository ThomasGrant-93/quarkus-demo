package org.example.app.quartz.repo;

import io.quarkus.hibernate.reactive.panache.PanacheRepositoryBase;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import org.example.app.quartz.domain.JobTask;

import java.util.List;

@ApplicationScoped
public class JobTaskRepository implements PanacheRepositoryBase<JobTask, Long> {
    public Uni<List<JobTask>> findEnabled() {
        return list("enabled = ?1", true);
    }

    public Uni<JobTask> findByKey(String key) {
        return find("taskKey = ?1", key).firstResult();
    }
}
