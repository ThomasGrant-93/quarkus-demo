insert into job_tasks(task_key, bean_name, cron, enabled, lock_ttl, misfire_policy, description)
values ('hello', 'hello-task', '0 0/1 * * * ?', true, 1, 'DoNothing', 'HelloTask каждую минуту');
