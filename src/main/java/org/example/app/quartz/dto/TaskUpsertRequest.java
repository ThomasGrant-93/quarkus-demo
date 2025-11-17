package org.example.app.quartz.dto;

public class TaskUpsertRequest {
    public String taskKey;        // для POST обязателен
    public String beanName;       // имя CDI-бина (совпадает с @TaskNamed)
    public String cronExpression; // cron
    public String misfirePolicy;  // "DoNothing" | "FireAndProceed"
    public Boolean enabled;       // null -> не менять
}
