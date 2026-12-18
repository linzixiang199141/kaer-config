ALTER TABLE subscription_ip ADD COLUMN last_applied BIGINT NULL;
CREATE INDEX idx_instance_report_ip ON instance_report(scope,name,client_ip,seen);
UPDATE subscription_ip p SET last_applied=(
 SELECT r.applied FROM instance_report r WHERE r.scope=p.scope AND r.name=p.name AND r.client_ip=p.ip
 AND r.seen=p.seen ORDER BY r.instance DESC,r.boot DESC LIMIT 1
) WHERE p.last_applied IS NULL;
