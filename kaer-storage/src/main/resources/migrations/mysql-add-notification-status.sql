-- 存量 MySQL 在升级 Server 前执行一次；历史报告的队列状态保持 NULL。
ALTER TABLE instance_report
  ADD COLUMN notified BIGINT NOT NULL DEFAULT 0,
  ADD COLUMN notify_error VARCHAR(256) NOT NULL DEFAULT '',
  ADD COLUMN notify_failed_version BIGINT NOT NULL DEFAULT 0,
  ADD COLUMN load_state VARCHAR(24) NOT NULL DEFAULT '',
  ADD COLUMN notification_pending BOOLEAN;
