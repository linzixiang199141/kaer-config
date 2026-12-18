CREATE TABLE IF NOT EXISTS delivery_plan (
 scope VARCHAR(256) NOT NULL, name VARCHAR(128) NOT NULL, revision BIGINT NOT NULL,
 stable BIGINT NOT NULL, candidate BIGINT NOT NULL, percentage INT NOT NULL,
 durability VARCHAR(16) NOT NULL, proof CHAR(64) NOT NULL, replica_id VARCHAR(36),
 PRIMARY KEY(scope,name,revision), INDEX idx_delivery_status(scope,durability,name,revision)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_bin;
CREATE TABLE IF NOT EXISTS delivery_ip (
 scope VARCHAR(256) NOT NULL, name VARCHAR(128) NOT NULL, revision BIGINT NOT NULL, ip VARCHAR(64) NOT NULL,
 PRIMARY KEY(scope,name,revision,ip)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_bin;
