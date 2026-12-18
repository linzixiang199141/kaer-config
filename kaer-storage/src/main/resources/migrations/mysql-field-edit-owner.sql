-- 在已有 MySQL 库升级前执行。旧记录缺少可信作者，保留 NULL 供核对。
SET @kaer_ddl = IF(EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE()
 AND table_name='field_edit' AND column_name='edit_owner'), 'SELECT 1',
 'ALTER TABLE field_edit ADD COLUMN edit_owner VARCHAR(64)');
PREPARE kaer_stmt FROM @kaer_ddl;
EXECUTE kaer_stmt;
DEALLOCATE PREPARE kaer_stmt;
SET @kaer_ddl = IF(EXISTS(SELECT 1 FROM information_schema.statistics WHERE table_schema=DATABASE()
 AND table_name='field_edit' AND index_name='idx_field_edit_owner'), 'SELECT 1',
 'CREATE INDEX idx_field_edit_owner ON field_edit(scope,name,edit_owner,active)');
PREPARE kaer_stmt FROM @kaer_ddl;
EXECUTE kaer_stmt;
DEALLOCATE PREPARE kaer_stmt;
