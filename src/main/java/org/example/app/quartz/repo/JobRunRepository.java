package org.example.app.quartz.repo;

import io.quarkus.hibernate.reactive.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;
import org.example.app.quartz.domain.JobRun;

@ApplicationScoped
public class JobRunRepository implements PanacheRepositoryBase<JobRun, Long> {
}
