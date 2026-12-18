-- 为已有 MySQL 库补充配置项编辑快照表。可重复执行。
CREATE TABLE IF NOT EXISTS field_edit (
 id VARCHAR(36) PRIMARY KEY, scope VARCHAR(256) NOT NULL, name VARCHAR(128) NOT NULL,
 field_key LONGTEXT NOT NULL, before_json LONGTEXT, after_json LONGTEXT, base_version BIGINT NOT NULL,
 active BOOLEAN NOT NULL, created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL
, INDEX idx_field_edit_pending(scope,name,active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_bin;
