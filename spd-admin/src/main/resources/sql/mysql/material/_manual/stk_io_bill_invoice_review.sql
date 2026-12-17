-- =============================================================================
-- 非 SqlInit 自动执行（material/_manual）
-- 不在 application.yml 的 upgrade-scripts / full-scripts 清单中。
-- 仅供手工运维、历史一次性补丁或对照；正式结构变更请写入 column.sql/table.sql 并 bump schema-version。
-- =============================================================================
-- 发票录入：复核入库/移交字段（已有库执行一次）
-- 注意：SqlInit upgrade-scripts 默认不跑本文件；存量升级请以 material/column.sql
-- （SCHEMA-GAP 2026-12-16 发票复核/移交列）为准，或手工执行本脚本。
-- review_status 0未复核 1已复核

SET @db = DATABASE();

SET @sql = (
  SELECT IF(
    EXISTS(
      SELECT 1 FROM information_schema.COLUMNS
      WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 'stk_io_bill' AND COLUMN_NAME = 'review_status'
    ),
    'SELECT 1',
    'ALTER TABLE stk_io_bill ADD COLUMN review_status int DEFAULT 0 COMMENT ''发票复核状态 0未复核 1已复核'' AFTER invoice_time'
  )
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = (
  SELECT IF(
    EXISTS(
      SELECT 1 FROM information_schema.COLUMNS
      WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 'stk_io_bill' AND COLUMN_NAME = 'review_by'
    ),
    'SELECT 1',
    'ALTER TABLE stk_io_bill ADD COLUMN review_by varchar(64) DEFAULT NULL COMMENT ''发票复核人账号'' AFTER review_status'
  )
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = (
  SELECT IF(
    EXISTS(
      SELECT 1 FROM information_schema.COLUMNS
      WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 'stk_io_bill' AND COLUMN_NAME = 'review_by_name'
    ),
    'SELECT 1',
    'ALTER TABLE stk_io_bill ADD COLUMN review_by_name varchar(64) DEFAULT NULL COMMENT ''发票复核人姓名'' AFTER review_by'
  )
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = (
  SELECT IF(
    EXISTS(
      SELECT 1 FROM information_schema.COLUMNS
      WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 'stk_io_bill' AND COLUMN_NAME = 'review_date'
    ),
    'SELECT 1',
    'ALTER TABLE stk_io_bill ADD COLUMN review_date varchar(32) DEFAULT NULL COMMENT ''发票复核时间'' AFTER review_by_name'
  )
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = (
  SELECT IF(
    EXISTS(
      SELECT 1 FROM information_schema.COLUMNS
      WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 'stk_io_bill' AND COLUMN_NAME = 'transfer_status'
    ),
    'SELECT 1',
    'ALTER TABLE stk_io_bill ADD COLUMN transfer_status int DEFAULT 0 COMMENT ''发票移交状态 0未移交 1已移交'' AFTER review_date'
  )
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = (
  SELECT IF(
    EXISTS(
      SELECT 1 FROM information_schema.COLUMNS
      WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 'stk_io_bill' AND COLUMN_NAME = 'transfer_by'
    ),
    'SELECT 1',
    'ALTER TABLE stk_io_bill ADD COLUMN transfer_by varchar(64) DEFAULT NULL COMMENT ''发票移交人账号'' AFTER transfer_status'
  )
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = (
  SELECT IF(
    EXISTS(
      SELECT 1 FROM information_schema.COLUMNS
      WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 'stk_io_bill' AND COLUMN_NAME = 'transfer_by_name'
    ),
    'SELECT 1',
    'ALTER TABLE stk_io_bill ADD COLUMN transfer_by_name varchar(64) DEFAULT NULL COMMENT ''发票移交人姓名'' AFTER transfer_by'
  )
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = (
  SELECT IF(
    EXISTS(
      SELECT 1 FROM information_schema.COLUMNS
      WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 'stk_io_bill' AND COLUMN_NAME = 'transfer_date'
    ),
    'SELECT 1',
    'ALTER TABLE stk_io_bill ADD COLUMN transfer_date varchar(32) DEFAULT NULL COMMENT ''发票移交时间'' AFTER transfer_by_name'
  )
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
