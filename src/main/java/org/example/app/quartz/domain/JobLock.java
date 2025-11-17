package org.example.app.quartz.domain;

import jakarta.persistence.*;

import java.time.OffsetDateTime;

@Entity
@Table(name = "job_lock")
public class JobLock {
    @Id
    @Column(name = "name", nullable = false, updatable = false)
    public String name;

    @Column(name = "holder", nullable = false)
    public String holder;

    @Column(name = "until_ts", nullable = false)
    public OffsetDateTime untilTs;

    @Version
    @Column(name = "version", nullable = false)
    public long version;
}
