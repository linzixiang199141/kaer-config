-- Run once after mysql-add-app-ip.sql. Existing addresses remain visible.
ALTER TABLE app_ip ADD COLUMN deleted BOOLEAN NOT NULL DEFAULT FALSE;
