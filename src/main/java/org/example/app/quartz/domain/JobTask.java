package org.example.app.quartz.domain;

import io.quarkus.hibernate.reactive.panache.PanacheEntityBase;
import jakarta.persistence.*;

@Entity
@Table(name = "job_tasks")
public class JobTask extends PanacheEntityBase {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "task_key", unique = true, nullable = false, length = 128)
    public String taskKey;

    @Column(name = "bean_name", nullable = false, length = 128)
    public String beanName;

    @Column(name = "cron", nullable = false, length = 64)
    public String cronExpression;

    @Column(nullable = false)
    public boolean enabled = true;

    @Column(name = "lock_ttl", nullable = false)
    public int lockTtl = 600;

    @Column(name = "misfire_policy", nullable = false, length = 32)
    public String misfirePolicy = "DoNothing";

    @Column(length = 256)
    public String description;
}
