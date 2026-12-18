
CREATE TABLE IF NOT EXISTS app_ip (
 scope VARCHAR(256) NOT NULL, ip VARCHAR(64) NOT NULL, online BOOLEAN NOT NULL,
 seen TIMESTAMP NULL, changed_at TIMESTAMP NULL, PRIMARY KEY(scope,ip), INDEX idx_app_ip_expiry(online,seen)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_bin;
CREATE TABLE IF NOT EXISTS app_ip_event (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, scope VARCHAR(256) NOT NULL, ip VARCHAR(64) NOT NULL,
 event_type VARCHAR(16) NOT NULL, reason VARCHAR(32) NOT NULL, event_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL, INDEX idx_app_ip_events(scope,id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_bin;

-- 回填可观测的最后上报时间；旧数据没有真实上下线事件时间。
INSERT INTO app_ip(scope,ip,online,seen)
SELECT scope,client_ip,false,MAX(seen) FROM instance_report
WHERE client_ip IS NOT NULL AND client_ip <> '' GROUP BY scope,client_ip
ON DUPLICATE KEY UPDATE ip=app_ip.ip;
