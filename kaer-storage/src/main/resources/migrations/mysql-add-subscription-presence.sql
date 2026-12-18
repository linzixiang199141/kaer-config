CREATE TABLE IF NOT EXISTS subscription_ip (
 scope VARCHAR(256) NOT NULL, name VARCHAR(128) NOT NULL, ip VARCHAR(64) NOT NULL, online BOOLEAN NOT NULL, deleted BOOLEAN NOT NULL DEFAULT FALSE,
 seen TIMESTAMP NULL, changed_at TIMESTAMP NULL, PRIMARY KEY(scope,name,ip), INDEX idx_subscription_ip_expiry(online,seen)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_bin;
CREATE TABLE IF NOT EXISTS subscription_ip_event (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, scope VARCHAR(256) NOT NULL, name VARCHAR(128) NOT NULL, ip VARCHAR(64) NOT NULL,
 event_type VARCHAR(16) NOT NULL, reason VARCHAR(32) NOT NULL, event_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL, INDEX idx_subscription_ip_events(scope,name,id), INDEX idx_subscription_ip_history(scope,name,ip,id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_bin;

-- Only session reports identify the subscription. Legacy IP events have no config-set name.
INSERT INTO subscription_ip(scope,name,ip,online,deleted,seen)
SELECT r.scope,r.name,r.client_ip,false,COALESCE(a.deleted,false),MAX(r.seen)
FROM instance_report r LEFT JOIN app_ip a ON a.scope=r.scope AND a.ip=r.client_ip
WHERE r.client_ip IS NOT NULL AND r.client_ip <> ''
GROUP BY r.scope,r.name,r.client_ip,a.deleted
ON DUPLICATE KEY UPDATE ip=subscription_ip.ip;
