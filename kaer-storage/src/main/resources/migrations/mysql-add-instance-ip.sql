-- 对已有 MySQL 库执行一次，已有历史行保留 NULL。
ALTER TABLE instance_report ADD COLUMN client_ip VARCHAR(64);
