-- Incremental columns: add_table_column procedure then CALL/ALTER.
-- Full CREATE TABLE lives in material/table.sql. This file must not contain CREATE TABLE.
-- Procedure body uses ASCII only so CREATE PROCEDURE is valid regardless of client charset.

DROP PROCEDURE IF EXISTS `add_table_column`;
/
CREATE PROCEDURE `add_table_column`(
    IN p_table_name VARCHAR(64),
    IN p_column_name VARCHAR(64),
    IN p_column_type VARCHAR(64),
    IN p_column_comment VARCHAR(256),
    IN p_default_value VARCHAR(256)
)
add_column_block:
BEGIN
    DECLARE v_column_exists INT DEFAULT 0;
    SET p_default_value = IFNULL(p_default_value, NULL);
    SET @dynamic_sql = '';
    IF p_table_name IS NULL OR p_table_name = ''
        OR p_column_name IS NULL OR p_column_name = ''
        OR p_column_type IS NULL OR p_column_type = ''
        OR p_column_comment IS NULL OR p_column_comment = '' THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'table/column/type/comment required';
END IF;
SELECT COUNT(*) INTO v_column_exists
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = p_table_name
      AND COLUMN_NAME = p_column_name;
IF v_column_exists > 0 THEN
        LEAVE add_column_block;
END IF;
    SET @dynamic_sql = CONCAT(
            'ALTER TABLE `', p_table_name, '` ADD COLUMN `', p_column_name, '` ', p_column_type, ' '
                       );
    IF p_default_value IS NOT NULL AND p_default_value != '' THEN
        SET @dynamic_sql = CONCAT(@dynamic_sql, 'DEFAULT ', QUOTE(p_default_value), ' ');
END IF;
    SET @dynamic_sql = CONCAT(@dynamic_sql, 'COMMENT ', QUOTE(p_column_comment));
    PREPARE stmt FROM @dynamic_sql;
    EXECUTE stmt;
    DEALLOCATE PREPARE stmt;
SET @dynamic_sql = '';
END;
/

DROP PROCEDURE IF EXISTS `widen_qty_price_amt_decimal`;
/
CREATE PROCEDURE `widen_qty_price_amt_decimal`()
BEGIN
    DECLARE done INT DEFAULT 0;
    DECLARE v_table VARCHAR(64);
    DECLARE v_col VARCHAR(64);
    DECLARE v_nullable VARCHAR(8);
    DECLARE v_default VARCHAR(256);
    DECLARE v_comment VARCHAR(1024);
    DECLARE cur CURSOR FOR
        SELECT c.TABLE_NAME, c.COLUMN_NAME, c.IS_NULLABLE, c.COLUMN_DEFAULT, IFNULL(c.COLUMN_COMMENT, '')
        FROM information_schema.COLUMNS c
        INNER JOIN information_schema.TABLES t
            ON t.TABLE_SCHEMA = c.TABLE_SCHEMA AND t.TABLE_NAME = c.TABLE_NAME AND t.TABLE_TYPE = 'BASE TABLE'
        WHERE c.TABLE_SCHEMA = DATABASE()
          AND c.DATA_TYPE = 'decimal'
          AND c.NUMERIC_SCALE IS NOT NULL
          AND c.NUMERIC_SCALE <= 2
          AND (
              c.COLUMN_NAME LIKE '%qty%'
              OR c.COLUMN_NAME LIKE '%quantity%'
              OR c.COLUMN_NAME LIKE '%price%'
              OR c.COLUMN_NAME LIKE '%amt%'
              OR c.COLUMN_NAME LIKE '%amount%'
          )
          AND c.TABLE_NAME NOT IN ('sys_print_setting', 'fd_location');
    DECLARE CONTINUE HANDLER FOR NOT FOUND SET done = 1;
    OPEN cur;
    read_loop: LOOP
        FETCH cur INTO v_table, v_col, v_nullable, v_default, v_comment;
        IF done = 1 THEN
            LEAVE read_loop;
        END IF;
        SET @dynamic_sql = CONCAT('ALTER TABLE `', v_table, '` MODIFY COLUMN `', v_col, '` decimal(18,6) ');
        IF v_nullable = 'NO' THEN
            SET @dynamic_sql = CONCAT(@dynamic_sql, 'NOT NULL ');
        END IF;
        IF v_default IS NOT NULL AND v_default != '' THEN
            SET @dynamic_sql = CONCAT(@dynamic_sql, 'DEFAULT ', v_default, ' ');
        END IF;
        SET @dynamic_sql = CONCAT(@dynamic_sql, 'COMMENT ', QUOTE(v_comment));
        PREPARE stmt FROM @dynamic_sql;
        EXECUTE stmt;
        DEALLOCATE PREPARE stmt;
    END LOOP;
    CLOSE cur;
END;
/
CALL widen_qty_price_amt_decimal();
/

CALL add_table_column('sys_user', 'message_reminder_keys', 'varchar(128)', 'message reminder keys warehouse department data', NULL);
/
CALL add_table_column('sys_post', 'message_reminder_keys', 'varchar(128)', 'message reminder keys warehouse department data', NULL);
/
CALL add_table_column('sys_user', 'message_reminder_popup_keys', 'varchar(128)', 'message reminder login popup keys warehouse department data', NULL);
/
CALL add_table_column('sys_post', 'message_reminder_popup_keys', 'varchar(128)', 'message reminder login popup keys warehouse department data', NULL);
/
CALL add_table_column('sys_user', 'home_page_keys', 'varchar(64)', 'home page auth keys simple,full,purchase,warehouse,department; empty=default simple', NULL);
/
CALL add_table_column('sys_post', 'home_page_keys', 'varchar(64)', 'home page auth keys simple,full,purchase,warehouse,department; empty=default simple', NULL);
/
CALL add_table_column('sys_user', 'default_warehouse_id', 'bigint', 'default warehouse id for business pages', NULL);
/
CALL add_table_column('sys_user', 'default_department_id', 'bigint', 'default department id for business pages', NULL);
/

-- ???????????bas_apply?????del_flag?????int?????????????????????????????0??
CALL add_table_column('bas_apply', 'del_flag', 'int', '??????????', 0);
/

CALL add_table_column('stk_inventory', 'batch_number', 'varchar(100)', '????', null);
/

CALL add_table_column('stk_dep_inventory', 'batch_number', 'varchar(100)', '????', null);
/

/* ????????????? ???????ID??stk_batch.id????????? */
CALL add_table_column('stk_dep_inventory', 'batch_id', 'bigint', '???????ID??stk_batch.id??', NULL);
/

-- ?????????????????????????????????????????????/??????
CALL add_table_column('stk_dep_inventory', 'warehouse_id', 'bigint', '????????????ID??????????????????????', NULL);
/
CALL add_table_column('stk_dep_inventory', 'begin_time', 'date', '??????????', NULL);
/
CALL add_table_column('stk_dep_inventory', 'end_time', 'date', '?????????', NULL);
/
CALL add_table_column('stk_dep_inventory', 'factory_id', 'bigint', '????????ID??fd_factory.factory_id??', NULL);
/

-- ???????????????????????
CALL add_table_column('stk_inventory', 'factory_id', 'bigint', '????????ID???????????????/??????????', NULL);
/

-- ????????????????
CALL add_table_column('t_hc_ck_flow', 'factory_id', 'bigint', '????????ID??fd_factory.factory_id??', NULL);
/

-- ?????????mysqldump ?????????????????????? PATH ????????
CALL add_table_column('sys_data_backup_config', 'mysqldump_path', 'varchar(500)', 'mysqldump????????????????????????????PATH????????', '');
/

-- ??????????????????????????
CALL add_table_column('t_hc_ks_flow', 'warehouse_id', 'bigint', '????????????ID???????????????', NULL);
/
CALL add_table_column('t_hc_ks_flow', 'factory_id', 'bigint', '????????ID??fd_factory.factory_id??', NULL);
/

-- ??? fd_department ????? ?????
CALL add_table_column(
  'fd_department',
  'referred_name',
  'varchar(64)',
  '?????',
  NULL
);
/* ??????? */
/
/* ??????? sys_user ????? ????????????????????????????????? */
CALL add_table_column(
  'sys_user',
  'referred_name',
  'varchar(64)',
  '?????',
  NULL
);
/
/* ????????? fd_warehouse_category ????? ????? */
CALL add_table_column(
  'fd_warehouse_category',
  'referred_name',
  'varchar(64)',
  '?????',
  NULL
);
/
/* ???????? fd_finance_category ????? ????? */
CALL add_table_column(
  'fd_finance_category',
  'referred_name',
  'varchar(64)',
  '?????',
  NULL
);
/
CALL add_table_column('fd_finance_category', 'tenant_id', 'varchar(36)', '?????ID(??sb_customer.customer_id)', NULL);
/
CALL add_table_column('fd_finance_category', 'remark', 'varchar(512)', '???', NULL);
/
CALL add_table_column('fd_finance_category', 'delete_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('fd_finance_category', 'delete_time', 'datetime', '????????????', NULL);
/
/* ??????? t_hc_ck_flow ????? ??????????/??????ID??UUID7 ??????? */
CALL add_table_column('t_hc_ck_flow', 'ref_bill_id', 'varchar(36)', '??????????ID??UUID7??', NULL);
/
CALL add_table_column('t_hc_ck_flow', 'ref_entry_id', 'varchar(36)', '?????????????ID??UUID7??', NULL);
/

/* ??????? t_hc_ck_flow ??????????????ID?????????????????????? */
CALL add_table_column('t_hc_ck_flow', 'batch_id', 'BIGINT', '???????ID??stk_batch.id??', NULL);
/
CALL add_table_column('t_hc_ck_flow', 'origin_business_type', 'varchar(64)', '???????????????????????????', NULL);
/
/* ????? stk_batch ????? ??????????/??????ID??UUID7 ??????? */
CALL add_table_column('stk_batch', 'ref_bill_id', 'varchar(36)', '??????????ID??UUID7??', NULL);
/
CALL add_table_column('stk_batch', 'ref_entry_id', 'varchar(36)', '?????????????ID??UUID7??', NULL);
/
/* ??????? fd_material ????? ????????????????ID????????????????????????? */
CALL add_table_column('fd_material', 'his_id', 'varchar(64)', '????????????????ID??HIS????', NULL);
/
/* ??????? fd_material ????? HIS????????ID???????HIS?????????????? */
CALL add_table_column('fd_material', 'his_charge_item_id', 'varchar(64)', 'HIS????????ID??v_charge_item.charge_item_id??', NULL);
/
/* ????????????????????????????/HIS ????????? ID ????? his_id???????? third_party_detail_id ??? sql/maintenance/upgrade_stk_initial_import_entry_hisid_decimal.sql?? */
CALL add_table_column('stk_initial_import_entry', 'his_id', 'varchar(128)', '??????/HIS????????????ID???????????? his_id??', NULL);
/
CALL add_table_column('stk_initial_import_entry', 'third_party_material_id', 'varchar(64)', '????????????????ID', NULL);
/
CALL add_table_column('stk_initial_import_entry', 'material_code', 'varchar(64)', '???????', NULL);
/
CALL add_table_column('stk_initial_import_entry', 'speci', 'varchar(255)', '???', NULL);
/
CALL add_table_column('stk_initial_import_entry', 'model', 'varchar(255)', '????', NULL);
/
CALL add_table_column('stk_initial_import_entry', 'register_no', 'varchar(128)', '??????', NULL);
/
CALL add_table_column('stk_initial_import_entry', 'medical_no', 'varchar(64)', '???????', NULL);
/
CALL add_table_column('stk_initial_import_entry', 'medical_name', 'varchar(255)', '??????', NULL);
/
CALL add_table_column('stk_initial_import_entry', 'main_barcode', 'varchar(128)', '???', NULL);
/
CALL add_table_column('stk_initial_import_entry', 'sub_barcode', 'varchar(128)', '?????????????', NULL);
/

CALL add_table_column('stk_io_bill_entry', 'suppler_id', 'varchar(128)', '???????ID??????????????????????????????id', NULL);
/
CALL add_table_column('stk_io_bill_entry', 'bill_no', 'varchar(64)', '???????????????????? bill_no?????????????????????', NULL);
/
CALL add_table_column('stk_io_bill_entry', 'warehouse_id', 'bigint', '?????????ID????????????????????????????', NULL);
/

CALL add_table_column('stk_io_profit_loss_entry', 'suppler_id', 'varchar(128)', '???????ID??????????????????????????????id', NULL);
/
/* ??????? fd_material ????? ???????????? */
CALL add_table_column('fd_material', 'selection_reason', 'varchar(512)', '????????????', NULL);
/

/* ?????????18???????????????????????????? fd_focus18 ????????????????????????????? */
CALL add_table_column('fd_material', 'focus18_category', 'varchar(100)', '18???????-????????', NULL);
/
CALL add_table_column('fd_material', 'focus18_class_code', 'varchar(100)', '18???????-??????????', NULL);
/
CALL add_table_column('fd_material', 'focus18_level1', 'varchar(200)', '18???????-?????????????????????', NULL);
/
CALL add_table_column('fd_material', 'focus18_level2', 'varchar(200)', '18???????-??????????????????????????', NULL);
/
CALL add_table_column('fd_material', 'focus18_level3', 'varchar(200)', '18???????-???????????????????????????????', NULL);
/
CALL add_table_column('fd_material', 'focus18_generic_code', 'varchar(100)', '18???????-?????????', NULL);
/
CALL add_table_column('fd_material', 'focus18_medical_generic_name', 'varchar(200)', '18???????-???????????', NULL);
/
CALL add_table_column('fd_material', 'focus18_material_code', 'varchar(100)', '18???????-????', NULL);
/
CALL add_table_column('fd_material', 'focus18_material', 'varchar(200)', '18???????-??', NULL);
/
CALL add_table_column('fd_material', 'focus18_feature_code', 'varchar(100)', '18???????-??????', NULL);
/
CALL add_table_column('fd_material', 'focus18_feature_param', 'varchar(500)', '18???????-?????????', NULL);
/

/* ??????? fd_material ????? ?????? */
CALL add_table_column('fd_material', 'is_billing', 'char(4)', '????????1=??,2=???', '2');
/
CALL add_table_column('fd_material', 'is_temporary_purchase', 'char(4)', '????????1=???,2=?', '2');
/
CALL add_table_column('fd_material', 'is_service_fee', 'char(4)', '?????????????1=???,2=?', '2');
/
CALL add_table_column('fd_material', 'is_sunshine_procurement', 'char(4)', '????????????1=???,2=?', '2');
/
CALL add_table_column('fd_material', 'sunshine_code', 'varchar(100)', '???????????', NULL);
/

/* ??????? fd_material ????? ???????????????????????? package_speci ???????Mapper ???????? */
CALL add_table_column('fd_material', 'min_package_qty', 'decimal(18,6)', '?????????????????????????????????????? 10 ???/?????', NULL);
/

/* ??????? fd_material ????? ????????????ID???????????????????????????? */
CALL add_table_column('fd_material', 'default_warehouse_id', 'bigint', '???????????????????ID???????????????????????', NULL);
/

/* ???????????????????????????0=????? 1=???????????????????????????(?????)???????????????????? */
CALL add_table_column('stk_dep_inventory', 'receipt_confirm_status', 'TINYINT', '???????????? 0????? 1???', '0');
/
/* ????????????????????????????????????????????????????????????????? */
CALL add_table_column('stk_dep_inventory', 'bill_id', 'BIGINT', '?????id(???????id)', NULL);
/
CALL add_table_column('stk_dep_inventory', 'bill_entry_id', 'BIGINT', '????????id(????????????id)', NULL);
/
CALL add_table_column('stk_dep_inventory', 'bill_no', 'varchar(100)', '????', NULL);
/
/* ???????????? table.sql ???????????????????? bill_no ???????????Mapper ??????? bill_no+??????????????????????? */
CALL add_table_column('stk_dep_inventory', 'out_order_no', 'varchar(100)', '????????', NULL);
/
CALL add_table_column('stk_dep_inventory', 'bill_type', 'INT', '??????? 201?????', NULL);
/
/* ????????????????????????????????????????????????????????????????????????? */
CALL add_table_column('stk_dep_inventory', 'remark', 'varchar(500)', '???', NULL);
/
/* ??????????????????????? */
CALL add_table_column('fd_department', 'tenant_id', 'varchar(36)', '?????ID(??sb_customer.customer_id)', NULL);
/
/* ?????????????/?????? */
CALL add_table_column('fd_department', 'remark', 'varchar(500)', '???', NULL);
/
/* ??????????????????????????????????????? his_dept_id??????????????????????????? */
/* SqlInitRunner ??????????? execute???????????????????????????????? allowMultiQueries?? */
SET @__db := DATABASE();
/
SET @__exist_his_dept := (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = @__db AND TABLE_NAME = 'fd_department' AND COLUMN_NAME = 'his_dept_id'
);
/
SET @__drop_his_sql := IF(@__exist_his_dept > 0,
  'ALTER TABLE fd_department DROP COLUMN `his_dept_id`',
  'SELECT ''skip_fd_department_his_dept_id'' AS msg'
);
/
PREPARE __stmt_his FROM @__drop_his_sql;
/
EXECUTE __stmt_his;
/
DEALLOCATE PREPARE __stmt_his;
/
/* fd_department??third_party_dept_id ???????? his_id??HIS??????ID??????????????????? his_id ?????? */
SET @__exist_tp := (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = @__db AND TABLE_NAME = 'fd_department' AND COLUMN_NAME = 'third_party_dept_id'
);
/
SET @__exist_his := (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = @__db AND TABLE_NAME = 'fd_department' AND COLUMN_NAME = 'his_id'
);
/
SET @__mig_sql := IF(@__exist_tp > 0 AND @__exist_his = 0,
  'ALTER TABLE fd_department CHANGE COLUMN `third_party_dept_id` `his_id` varchar(128) DEFAULT NULL COMMENT ''HIS??????ID''',
  IF(@__exist_his = 0,
    'ALTER TABLE fd_department ADD COLUMN `his_id` varchar(128) DEFAULT NULL COMMENT ''HIS??????ID''',
    'SELECT ''skip_fd_department_his_id'' AS msg'
  )
);
/
PREPARE __stmt_mig FROM @__mig_sql;
/
EXECUTE __stmt_mig;
/
DEALLOCATE PREPARE __stmt_mig;
/
CALL add_table_column('sys_user', 'his_id', 'varchar(128)', 'HIS?????????ID', NULL);
/
CALL add_table_column('fd_warehouse_category', 'his_id', 'varchar(128)', 'HIS????????????ID', NULL);
/
CALL add_table_column('fd_finance_category', 'his_id', 'varchar(128)', 'HIS???????????ID', NULL);
/
CALL add_table_column('fd_finance_category', 'parent_id', 'bigint(20)', '???????????ID', NULL);
/
CALL add_table_column('fd_department', 'parent_id', 'bigint(20)', '??????ID', NULL);
/
CALL add_table_column('fd_department', 'del_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('fd_department', 'del_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('fd_department', 'campus', 'varchar(128)', '??????', NULL);
/
CALL add_table_column('fd_department', 'status', 'char(1)', '????????????????? is_use_status??1???? 2???????', '1');
/
/* ???????????????????????????????????????????????????????????????????? */
CALL add_table_column('fd_warehouse', 'tenant_id', 'varchar(36)', '?????ID(??sb_customer.customer_id)', NULL);
/
CALL add_table_column('fd_warehouse', 'del_by', 'varchar(100)', '?????????', NULL);
/
CALL add_table_column('fd_warehouse', 'del_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('stk_io_bill', 'tenant_id', 'varchar(36)', '?????ID(??sb_customer.customer_id)', NULL);
/
CALL add_table_column('stk_io_bill', 'delete_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('stk_io_bill', 'delete_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('stk_inventory', 'tenant_id', 'varchar(36)', '?????ID(??sb_customer.customer_id)', NULL);
/
CALL add_table_column('stk_dep_inventory', 'tenant_id', 'varchar(36)', '?????ID(??sb_customer.customer_id)', NULL);
/
CALL add_table_column('bas_apply', 'tenant_id', 'varchar(36)', '?????ID(??sb_customer.customer_id)', NULL);
/
/* ????????????? sys_post?????????????????????????? */
CALL add_table_column('sys_post', 'tenant_id', 'varchar(36)', '?????ID(??sb_customer.customer_id)', NULL);
/
CALL add_table_column('sys_post_department', 'tenant_id', 'varchar(36)', '?????ID(??sb_customer.customer_id)', NULL);
/
CALL add_table_column('sys_post_menu', 'tenant_id', 'varchar(36)', '?????ID(??sb_customer.customer_id)', NULL);
/
CALL add_table_column('sys_post_warehouse', 'tenant_id', 'varchar(36)', '?????ID(??sb_customer.customer_id)', NULL);
/
/* ????????????????????????????????????????????sb_customer ????????????? */
CALL add_table_column('sb_customer', 'hc_status', 'char(1)', '?????????????0?? 1???????', '0');
/
CALL add_table_column('sb_customer', 'hc_planned_disable_time', 'datetime', '????????????????????????', NULL);
/
CALL add_table_column('sb_customer', 'price_decimal_places', 'tinyint', '???????(0-6????)', '3');
/
CALL add_table_column('sb_customer', 'amount_decimal_places', 'tinyint', '???????(0-6????)', '3');
/
CALL add_table_column('sb_customer', 'money_round_mode', 'varchar(16)', '金额舍入HALF_UP/HALF_EVEN/DOWN', 'HALF_UP');
/
CALL add_table_column('sb_customer', 'social_credit_code', 'varchar(32)', '社会统一信用代码', NULL);
/
CALL add_table_column('sb_customer', 'address', 'varchar(255)', '地址', NULL);
/
CALL add_table_column('sb_customer', 'contact_name', 'varchar(64)', '联系人', NULL);
/
CALL add_table_column('sb_customer', 'contact_phone', 'varchar(32)', '联系人电话', NULL);
/
/* ========== ???????????????????????????????????? ========== */
CALL add_table_column('stk_io_bill_entry', 'main_barcode', 'varchar(128)', '????????????', NULL);
/
CALL add_table_column('stk_io_bill_entry', 'sub_barcode', 'varchar(128)', '?????????????', NULL);
/
CALL add_table_column('stk_io_bill_entry', 'tenant_id', 'varchar(36)', '?????ID(??sb_customer.customer_id)', NULL);
/
CALL add_table_column('stk_io_bill_entry', 'create_by', 'varchar(64)', '???????', NULL);
/
CALL add_table_column('stk_io_bill_entry', 'create_time', 'datetime', '??????????', NULL);
/
CALL add_table_column('stk_io_bill_entry', 'update_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('stk_io_bill_entry', 'update_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('stk_io_bill_entry', 'delete_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('stk_io_bill_entry', 'delete_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('stk_inventory', 'main_barcode', 'varchar(128)', '????????????', NULL);
/
CALL add_table_column('stk_inventory', 'sub_barcode', 'varchar(128)', '?????????????', NULL);
/
CALL add_table_column('stk_dep_inventory', 'main_barcode', 'varchar(128)', '????????????', NULL);
/
CALL add_table_column('stk_dep_inventory', 'sub_barcode', 'varchar(128)', '?????????????', NULL);
/
CALL add_table_column('t_hc_ck_flow', 'main_barcode', 'varchar(128)', '????????????', NULL);
/
CALL add_table_column('t_hc_ck_flow', 'sub_barcode', 'varchar(128)', '?????????????', NULL);
/
CALL add_table_column('t_hc_ks_flow', 'main_barcode', 'varchar(128)', '????????????', NULL);
/
CALL add_table_column('t_hc_ks_flow', 'sub_barcode', 'varchar(128)', '?????????????', NULL);
/
CALL add_table_column('stk_io_stocktaking_entry', 'main_barcode', 'varchar(128)', '????????????', NULL);
/
CALL add_table_column('stk_io_stocktaking_entry', 'sub_barcode', 'varchar(128)', '?????????????', NULL);
/
CALL add_table_column('stk_io_profit_loss_entry', 'main_barcode', 'varchar(128)', '????????????', NULL);
/
CALL add_table_column('stk_io_profit_loss_entry', 'sub_barcode', 'varchar(128)', '?????????????', NULL);
/
/* ???????????????????????????????????????? */
CALL add_table_column('t_hc_ks_xh_entry', 'main_barcode', 'varchar(128)', '????????????', NULL);
/
CALL add_table_column('t_hc_ks_xh_entry', 'sub_barcode', 'varchar(128)', '?????????????', NULL);
/
/* ????????????????/?????????????????? */
CALL add_table_column('t_hc_ks_xh', 'delete_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('t_hc_ks_xh', 'delete_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('t_hc_ks_xh', 'reverse_flag', 'int', '????????????(0?1???)', '0');
/
CALL add_table_column('t_hc_ks_xh', 'reverse_of_consume_id', 'bigint', '???????????ID', NULL);
/
CALL add_table_column('t_hc_ks_xh', 'reverse_of_bill_no', 'varchar(64)', '????????????', NULL);
/
CALL add_table_column('t_hc_ks_xh', 'bill_source', 'varchar(32)', '?????(MANUAL/HIS_MIRROR_BATCH??)', NULL);
/
CALL add_table_column('t_hc_ks_xh', 'disallow_reverse', 'tinyint', '??????????????(1??)', '0');
/
CALL add_table_column('t_hc_ks_xh', 'his_fetch_batch_id', 'varchar(36)', 'HIS???????????ID(????????fetch_batch_id?????)', NULL);
/
CALL add_table_column('t_hc_ks_xh', 'inspect_team_dept_id', 'bigint', 'inspect team dept id (fd_department.id, optional)', NULL);
/
CALL add_table_column('t_hc_ks_xh_entry', 'delete_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('t_hc_ks_xh_entry', 'delete_time', 'datetime', '????????????', NULL);
/
/* ?????????????????????????????????????????????????????????????????? */
CALL add_table_column('t_hc_ks_xh_entry', 'dep_inventory_id', 'bigint', '?????????ID(stk_dep_inventory.id)', NULL);
/
CALL add_table_column('t_hc_ks_xh_entry', 'gz_dep_inventory_id', 'bigint', '?????????????????? gz_dep_inventory.id', NULL);
/
CALL add_table_column('t_hc_ks_xh_entry', 'kc_no', 'bigint', '??????????ID(stk_inventory.id)', NULL);
/
CALL add_table_column('t_hc_ks_xh_entry', 'batch_id', 'bigint', '??????ID(stk_batch.id)', NULL);
/
CALL add_table_column('t_hc_ks_xh_entry', 'warehouse_id', 'bigint', '????????????ID', NULL);
/
CALL add_table_column('t_hc_ks_xh_entry', 'department_id', 'bigint', '???ID', NULL);
/
CALL add_table_column('t_hc_ks_xh_entry', 'supplier_id', 'varchar(128)', '???????ID', NULL);
/
CALL add_table_column('t_hc_ks_xh_entry', 'factory_id', 'bigint', '????????ID(fd_factory.factory_id)', NULL);
/
CALL add_table_column('t_hc_ks_xh_entry', 'material_no', 'varchar(128)', '????????', NULL);
/
CALL add_table_column('t_hc_ks_xh_entry', 'material_date', 'datetime', '??????????', NULL);
/
CALL add_table_column('t_hc_ks_xh_entry', 'warehouse_date', 'datetime', '???????????', NULL);
/
CALL add_table_column('t_hc_ks_xh_entry', 'settlement_type', 'varchar(16)', '????????', NULL);
/
CALL add_table_column('t_hc_ks_xh_entry', 'material_name', 'varchar(256)', '??????????', NULL);
/
CALL add_table_column('t_hc_ks_xh_entry', 'material_speci', 'varchar(256)', '???????', NULL);
/
CALL add_table_column('t_hc_ks_xh_entry', 'material_model', 'varchar(256)', '????????', NULL);
/
CALL add_table_column('t_hc_ks_xh_entry', 'material_factory_id', 'bigint', '????????ID????(fd_factory.factory_id)', NULL);
/
CALL add_table_column('t_hc_ks_xh_entry', 'src_consume_id', 'bigint', '???????????ID(???????????)', NULL);
/
CALL add_table_column('t_hc_ks_xh_entry', 'src_consume_bill_no', 'varchar(64)', '????????????(???????????)', NULL);
/
CALL add_table_column('t_hc_ks_xh_entry', 'src_consume_entry_id', 'bigint', '?????????????ID(?????????????ID)', NULL);
/
CALL add_table_column('t_hc_ks_xh_entry', 'src_consume_qty', 'decimal(18,6)', '??????????????????', NULL);
/
CALL add_table_column('t_hc_ks_xh_entry', 'src_can_reverse_qty', 'decimal(18,6)', '?????????????????????????????', NULL);
/
/* ????????????t_hc_ks_xh_entry ?????????? batch_numer????????/??? batch_number */
SET @__db := DATABASE();
/
SET @__ksxh_exist_old := (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = @__db AND TABLE_NAME = 't_hc_ks_xh_entry' AND COLUMN_NAME = 'batch_numer'
);
/
SET @__ksxh_exist_new := (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = @__db AND TABLE_NAME = 't_hc_ks_xh_entry' AND COLUMN_NAME = 'batch_number'
);
/
SET @__ksxh_batch_sql := IF(@__ksxh_exist_old > 0 AND @__ksxh_exist_new = 0,
  'ALTER TABLE t_hc_ks_xh_entry CHANGE COLUMN `batch_numer` `batch_number` varchar(100) DEFAULT NULL COMMENT ''????''',
  IF(@__ksxh_exist_new = 0,
    'ALTER TABLE t_hc_ks_xh_entry ADD COLUMN `batch_number` varchar(100) DEFAULT NULL COMMENT ''????''',
    'SELECT ''skip_t_hc_ks_xh_entry_batch_number'' AS msg'
  )
);
/
PREPARE __stmt_ksxh_batch FROM @__ksxh_batch_sql;
/
EXECUTE __stmt_ksxh_batch;
/
DEALLOCATE PREPARE __stmt_ksxh_batch;
/
/* t_hc_ks_xh_entry_ref ????????? material/table.sql */
/
/* ???????????????????????? */
CALL add_table_column('stk_batch', 'tenant_id', 'varchar(36)', '?????ID(??sb_customer.customer_id)', NULL);
/

/* ========== ??????????????????????????????????????????????????? ==========
   ??????batch_source???????? RK/ZR ????lx??origin_* ?????????????????*/
CALL add_table_column('stk_batch', 'origin_bill_type', 'int', '???????????stk_io_bill.bill_type??', NULL);
/
CALL add_table_column('stk_batch', 'origin_flow_lx', 'varchar(16)', '????lx????RK/ZR/PY/QC????', NULL);
/
CALL add_table_column('stk_batch', 'origin_business_type', 'varchar(64)', '???????????????????????????', NULL);
/
CALL add_table_column('stk_batch', 'origin_from_warehouse_id', 'bigint', '??????ID????????????????????', NULL);
/
CALL add_table_column('stk_batch', 'origin_to_warehouse_id', 'bigint', '?????????ID/???????ID????????????????????', NULL);
/
/* ========== ????????????????(?????)???????????????????????????????? ========== */
CALL add_table_column('stk_initial_import', 'tenant_id', 'varchar(36)', '?????ID(??sb_customer.customer_id)', NULL);
/
CALL add_table_column('bas_apply_template', 'tenant_id', 'varchar(36)', '?????ID(??sb_customer.customer_id)', NULL);
/
CALL add_table_column('t_hc_ks_xh', 'tenant_id', 'varchar(36)', '?????ID(??sb_customer.customer_id)', NULL);
/
CALL add_table_column('stk_io_stocktaking', 'tenant_id', 'varchar(36)', '?????ID(??sb_customer.customer_id)', NULL);
/
/* stk_io_stocktaking ?????? material/table.sql ????????????????????????????????? */
CALL add_table_column('stk_io_stocktaking', 'stock_no', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('stk_io_stocktaking', 'suppler_id', 'bigint', '???????ID', NULL);
/
CALL add_table_column('stk_io_stocktaking', 'stock_date', 'date', '????????????', NULL);
/
CALL add_table_column('stk_io_stocktaking', 'warehouse_id', 'bigint', '????ID', NULL);
/
CALL add_table_column('stk_io_stocktaking', 'department_id', 'bigint', '???ID', NULL);
/
CALL add_table_column('stk_io_stocktaking', 'stock_status', 'int', '????????????', NULL);
/
CALL add_table_column('stk_io_stocktaking', 'user_id', 'bigint', '??????', NULL);
/
CALL add_table_column('stk_io_stocktaking', 'stock_type', 'int', '??????????', NULL);
/
CALL add_table_column('stk_io_stocktaking', 'del_flag', 'int', '??????????', 0);
/
CALL add_table_column('stk_io_stocktaking', 'audit_date', 'datetime', '????????', NULL);
/
CALL add_table_column('stk_io_stocktaking', 'create_by', 'varchar(64)', '???????', NULL);
/
CALL add_table_column('stk_io_stocktaking', 'create_time', 'datetime', '??????????', NULL);
/
CALL add_table_column('stk_io_stocktaking', 'update_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('stk_io_stocktaking', 'update_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('stk_io_stocktaking', 'remark', 'varchar(500)', '???', NULL);
/
CALL add_table_column('stk_io_stocktaking', 'is_month_init', 'int', '?????????', NULL);
/
CALL add_table_column('stk_io_profit_loss', 'tenant_id', 'varchar(36)', '?????ID(??sb_customer.customer_id)', NULL);
/
/* stk_io_profit_loss ?????? material/table.sql ?? */
CALL add_table_column('stk_io_profit_loss', 'bill_no', 'varchar(64)', '???????', NULL);
/
CALL add_table_column('stk_io_profit_loss', 'stocktaking_id', 'bigint', '?????????????ID', NULL);
/
CALL add_table_column('stk_io_profit_loss', 'stocktaking_no', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('stk_io_profit_loss', 'warehouse_id', 'bigint', '????ID', NULL);
/
CALL add_table_column('stk_io_profit_loss', 'bill_status', 'int', '????????? 1???? 2???', 1);
/
CALL add_table_column('stk_io_profit_loss', 'audit_by', 'varchar(64)', '???', NULL);
/
CALL add_table_column('stk_io_profit_loss', 'audit_date', 'datetime', '????????', NULL);
/
CALL add_table_column('stk_io_profit_loss', 'create_time', 'datetime', '??????????', NULL);
/
CALL add_table_column('stk_io_profit_loss', 'create_by', 'varchar(64)', '?????', NULL);
/
CALL add_table_column('stk_io_profit_loss', 'update_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('stk_io_profit_loss', 'update_by', 'varchar(64)', '???????', NULL);
/
CALL add_table_column('stk_io_profit_loss', 'del_flag', 'int', '??????????', 0);
/
CALL add_table_column('wh_fixed_number', 'tenant_id', 'varchar(36)', '?????ID(??sb_customer.customer_id)', NULL);
/
CALL add_table_column('dept_fixed_number', 'tenant_id', 'varchar(36)', '?????ID(??sb_customer.customer_id)', NULL);
/
/* ??????????????????????????????????????????? del_flag ??????? */
CALL add_table_column('wh_fixed_number', 'remark', 'varchar(512)', '???', NULL);
/
CALL add_table_column('wh_fixed_number', 'delete_by', 'varchar(64)', '???????', NULL);
/
CALL add_table_column('wh_fixed_number', 'delete_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('wh_fixed_number', 'enable_status', 'char(1) NOT NULL', '????????????0???? 1???????', '0');
/
CALL add_table_column('wh_fixed_number', 'disable_by', 'varchar(64)', '??????', NULL);
/
CALL add_table_column('wh_fixed_number', 'disable_time', 'datetime', '???????????', NULL);
/
CALL add_table_column('dept_fixed_number', 'remark', 'varchar(512)', '???', NULL);
/
CALL add_table_column('dept_fixed_number', 'delete_by', 'varchar(64)', '???????', NULL);
/
CALL add_table_column('dept_fixed_number', 'delete_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('fd_material_import', 'tenant_id', 'varchar(36)', '?????ID(??sb_customer.customer_id)', NULL);
/
/* ?????????????????????????ID ???????????????/????? */
CALL add_table_column('t_hc_ck_flow', 'tenant_id', 'varchar(36)', '?????ID(??sb_customer.customer_id)', NULL);
/
CALL add_table_column('t_hc_ks_flow', 'tenant_id', 'varchar(36)', '?????ID(??sb_customer.customer_id)', NULL);
/
CALL add_table_column('t_hc_ks_flow', 'batch_id', 'BIGINT', '???????ID??stk_batch.id??', NULL);
/
CALL add_table_column('t_hc_ks_flow', 'origin_business_type', 'varchar(64)', '???????????????????????????', NULL);
/
/* ????/???????????????????? */
CALL add_table_column('t_hc_ck_flow', 'delete_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('t_hc_ck_flow', 'delete_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('t_hc_ks_flow', 'delete_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('t_hc_ks_flow', 'delete_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('fd_material_status_log', 'tenant_id', 'varchar(36)', '?????ID(??sb_customer.customer_id)', NULL);
/
CALL add_table_column('fd_material_change_log', 'tenant_id', 'varchar(36)', '?????ID(??sb_customer.customer_id)', NULL);
/
/* ========== ???????????????????????????? + ???/???? ========== */
CALL add_table_column('gz_order', 'tenant_id', 'varchar(36)', '?????ID(??sb_customer.customer_id)', NULL);
/
CALL add_table_column('gz_order', 'department_id', 'bigint', '???ID', NULL);
/
CALL add_table_column('gz_order', 'is_follow_flag', 'varchar(16)', '???????', NULL);
/
CALL add_table_column('gz_order', 'del_flag', 'int', '??????????', 0);
/
CALL add_table_column('gz_order', 'delete_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('gz_order', 'delete_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('gz_order', 'audit_date', 'datetime', '????????', NULL);
/
CALL add_table_column('gz_order', 'audit_by', 'varchar(64)', '???', NULL);
/
CALL add_table_column('gz_order_entry', 'master_barcode', 'varchar(128)', '???', NULL);
/
CALL add_table_column('gz_order_entry', 'secondary_barcode', 'varchar(128)', '????', NULL);
/
CALL add_table_column('gz_order_entry', 'warehouse_id', 'bigint', '????ID', NULL);
/
CALL add_table_column('gz_order_entry', 'bill_no', 'varchar(64)', '????????', NULL);
/
CALL add_table_column('gz_refund_goods_entry', 'warehouse_id', 'bigint', '????ID', NULL);
/
CALL add_table_column('gz_refund_goods_entry', 'bill_no', 'varchar(64)', '????????', NULL);
/
CALL add_table_column('gz_refund_goods_entry', 'department_id', 'bigint', '???ID', NULL);
/
CALL add_table_column('gz_shipment_entry', 'warehouse_id', 'bigint', '????ID', NULL);
/
CALL add_table_column('gz_shipment_entry', 'bill_no', 'varchar(64)', '????????', NULL);
/
CALL add_table_column('gz_refund_stock_entry', 'warehouse_id', 'bigint', '????ID', NULL);
/
CALL add_table_column('gz_refund_stock_entry', 'bill_no', 'varchar(64)', '????????', NULL);
/
CALL add_table_column('gz_shipment_entry', 'department_id', 'bigint', '???ID', NULL);
/
CALL add_table_column('gz_refund_stock_entry', 'department_id', 'bigint', '???ID', NULL);
/
CALL add_table_column('gz_depot_inventory', 'tenant_id', 'varchar(36)', '?????ID(??sb_customer.customer_id)', NULL);
/
/* ========== ???????????????????????/?????/????????????????????????????????????????????????????????? ========== */
CALL add_table_column('stk_io_bill', 'settlement_type', 'varchar(16)', '???????? 1????????? 2????????? 3?????????????????????', NULL);
/
CALL add_table_column('stk_io_bill_entry', 'settlement_type', 'varchar(16)', '?????????????????????', NULL);
/
CALL add_table_column('stk_io_bill_entry', 'material_name', 'varchar(256)', '??????????????', NULL);
/
CALL add_table_column('stk_io_bill_entry', 'material_speci', 'varchar(256)', '???????????', NULL);
/
CALL add_table_column('stk_io_bill_entry', 'material_model', 'varchar(256)', '????????????', NULL);
/
CALL add_table_column('stk_io_bill_entry', 'material_factory_id', 'bigint', '????????ID????????fd_factory.factory_id??', NULL);
/
-- ????????????????? / ?????????????????????????????????????????? wh_wh_apply_ck_entry_ref??
CALL add_table_column('stk_io_bill', 'd_apply_id', 'varchar(32)', '??????????ID??bas_apply.id??', NULL);
/
CALL add_table_column('stk_io_bill', 'wh_warehouse_apply_id', 'varchar(36)', '?????????????????wh_warehouse_apply.id??', NULL);
/
CALL add_table_column('stk_io_bill', 'wh_warehouse_apply_bill_no', 'varchar(64)', '?????????????????????', NULL);
/
CALL add_table_column('stk_io_bill', 'delivery_ref_warehouse_id', 'varchar(128)', '????????????????????????ID????', NULL);
/
CALL add_table_column('stk_io_bill', 'delivery_ref_warehouse_name', 'varchar(256)', '??????????????????????????????', NULL);
/
CALL add_table_column('stk_io_bill', 'delivery_ref_supplier_id', 'varchar(128)', '???????????????????????????ID????', NULL);
/
CALL add_table_column('stk_io_bill', 'delivery_ref_supplier_name', 'varchar(256)', '?????????????????????????????????', NULL);
/
CALL add_table_column('stk_io_bill', 'delivery_ref_dept_id', 'varchar(128)', '???????????????????????????ID????', NULL);
/
CALL add_table_column('stk_io_bill', 'delivery_ref_dept_name', 'varchar(256)', '?????????????????????????????????', NULL);
/
CALL add_table_column('stk_io_bill_entry', 'wh_apply_entry_id', 'varchar(36)', '????????????????ID?????????????????????', NULL);
/
CALL add_table_column('stk_inventory', 'settlement_type', 'varchar(16)', '???????????????????????', NULL);
/
CALL add_table_column('stk_dep_inventory', 'settlement_type', 'varchar(16)', '???????????????????????', NULL);
/
CALL add_table_column('stk_inventory', 'material_name', 'varchar(256)', '??????????????', NULL);
/
CALL add_table_column('stk_inventory', 'material_speci', 'varchar(256)', '???????????', NULL);
/
CALL add_table_column('stk_inventory', 'material_model', 'varchar(256)', '????????????', NULL);
/
CALL add_table_column('stk_inventory', 'material_factory_id', 'bigint', '????????ID????????fd_factory.factory_id??', NULL);
/
CALL add_table_column('stk_dep_inventory', 'material_name', 'varchar(256)', '??????????????', NULL);
/
CALL add_table_column('stk_dep_inventory', 'material_speci', 'varchar(256)', '???????????', NULL);
/
CALL add_table_column('stk_dep_inventory', 'material_model', 'varchar(256)', '????????????', NULL);
/
CALL add_table_column('stk_dep_inventory', 'material_factory_id', 'bigint', '????????ID????????fd_factory.factory_id??', NULL);
/
/* ????????????????ID */
CALL add_table_column('fin_invoice', 'supplier_id', 'bigint(20)', '???????ID', NULL);
/
/* ========== ??????????????????????? invoice_id????????????????????????id/??????????????????? ========== */
CALL add_table_column('supp_settlement_bill_entry', 'wh_settlement_id', 'varchar(36)', '????????????ID??UUID7??', NULL);
/
CALL add_table_column('supp_settlement_bill_entry', 'wh_settlement_bill_no', 'varchar(64)', '?????????????', NULL);
/
/* ?????????????????????????????????????????????????????????????????????????????????????????????????? */
CALL add_table_column('supp_settlement_invoice', 'delete_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('supp_settlement_invoice', 'delete_time', 'datetime', '????????????', NULL);
/
/* ========== ????????????????????????????????????????????? del_flag ?????????????????? ========== */
CALL add_table_column('stk_initial_import', 'delete_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('stk_initial_import', 'delete_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('stk_initial_import_entry', 'delete_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('stk_initial_import_entry', 'delete_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('bas_apply_template', 'delete_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('bas_apply_template', 'delete_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('wh_settlement_bill_entry', 'delete_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('wh_settlement_bill_entry', 'delete_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('supp_settlement_bill_entry', 'delete_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('supp_settlement_bill_entry', 'delete_time', 'datetime', '????????????', NULL);
/

-- ============================================================
-- ???????????????????????????????????????????????????????????????????????????????????????????????ID/????ID
-- ???? add_table_column ????????????????????????????
-- ??????????????????? material/column.sql ???? add_table_column ????
-- ??????/????????????
-- ============================================================

-- ========== ????????????? ==========
-- create_by varchar(64), create_time datetime, update_by varchar(64), update_time datetime
-- delete_by varchar(64), delete_time datetime
-- tenant_id varchar(36) ??? customer_id char(36)???? sys_user ????? customer_id??

-- bas_apply_entry
CALL add_table_column('bas_apply_entry', 'create_by', 'varchar(64)', '???????', NULL);
/
CALL add_table_column('bas_apply_entry', 'create_time', 'datetime', '??????????', NULL);
/
CALL add_table_column('bas_apply_entry', 'update_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('bas_apply_entry', 'update_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('bas_apply_entry', 'delete_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('bas_apply_entry', 'delete_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('bas_apply_entry', 'tenant_id', 'varchar(36)', '?????ID(??sb_customer.customer_id)', NULL);
/
CALL add_table_column('bas_apply_entry', 'stock_warehouse_id', 'bigint', '??????????????????????????????(fd_warehouse.id)???????????????????????', NULL);
/

-- bas_apply_template??????? create_by ????? delete/tenant ??????
CALL add_table_column('bas_apply_template', 'tenant_id', 'varchar(36)', '?????ID', NULL);
/
CALL add_table_column('bas_apply_template', 'delete_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('bas_apply_template', 'delete_time', 'datetime', '????????????', NULL);
/

-- bas_apply_template_entry
CALL add_table_column('bas_apply_template_entry', 'create_by', 'varchar(64)', '???????', NULL);
/
CALL add_table_column('bas_apply_template_entry', 'create_time', 'datetime', '??????????', NULL);
/
CALL add_table_column('bas_apply_template_entry', 'update_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('bas_apply_template_entry', 'update_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('bas_apply_template_entry', 'delete_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('bas_apply_template_entry', 'delete_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('bas_apply_template_entry', 'tenant_id', 'varchar(36)', '?????ID', NULL);
/

-- dep_inventory_warning
CALL add_table_column('dep_inventory_warning', 'create_by', 'varchar(64)', '???????', NULL);
/
CALL add_table_column('dep_inventory_warning', 'create_time', 'datetime', '??????????', NULL);
/
CALL add_table_column('dep_inventory_warning', 'update_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('dep_inventory_warning', 'update_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('dep_inventory_warning', 'delete_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('dep_inventory_warning', 'delete_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('dep_inventory_warning', 'tenant_id', 'varchar(36)', '?????ID', NULL);
/

-- dep_purchase_apply
CALL add_table_column('dep_purchase_apply', 'create_by', 'varchar(64)', '???????', NULL);
/
CALL add_table_column('dep_purchase_apply', 'create_time', 'datetime', '??????????', NULL);
/
CALL add_table_column('dep_purchase_apply', 'update_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('dep_purchase_apply', 'update_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('dep_purchase_apply', 'delete_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('dep_purchase_apply', 'delete_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('dep_purchase_apply', 'tenant_id', 'varchar(36)', '?????ID', NULL);
/
CALL add_table_column('dep_purchase_apply', 'audit_by', 'varchar(36)', '???', NULL);
/
CALL add_table_column('dep_purchase_apply', 'audit_date', 'datetime', '????????', NULL);
/
CALL add_table_column('dep_purchase_apply', 'src_agg_apply_id', 'varchar(36)', '????????????????ID(UUID7)', NULL);
/
CALL add_table_column('dep_purchase_apply', 'src_agg_bill_no', 'varchar(64)', '?????????????????', NULL);
/
CALL add_table_column('dep_purchase_apply', 'purchase_plan_ref_status', 'tinyint', '???????????????0???????? 1??????????? 2??????????? 3?????????????', '0');
/
CALL add_table_column('dep_purchase_apply', 'outbound_ref_status', 'tinyint', '????????????0???????? 1??????????? 2???????????', '0');
/
CALL add_table_column('dep_purchase_apply', 'receipt_status', 'tinyint', '????????0????? 1??? 2????????', '0');
/

-- dep_purchase_apply_entry
CALL add_table_column('dep_purchase_apply_entry', 'create_by', 'varchar(64)', '???????', NULL);
/
CALL add_table_column('dep_purchase_apply_entry', 'create_time', 'datetime', '??????????', NULL);
/
CALL add_table_column('dep_purchase_apply_entry', 'update_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('dep_purchase_apply_entry', 'update_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('dep_purchase_apply_entry', 'delete_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('dep_purchase_apply_entry', 'delete_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('dep_purchase_apply_entry', 'tenant_id', 'varchar(36)', '?????ID', NULL);
/
CALL add_table_column('dep_purchase_apply_entry', 'del_time', 'datetime', '????????????(???????)', NULL);
/
CALL add_table_column('dep_purchase_apply_entry', 'del_by', 'varchar(100)', '?????????(???????)', NULL);
/
CALL add_table_column('dep_purchase_apply_entry', 'src_agg_entry_id', 'varchar(36)', '???????????????????ID(UUID7)', NULL);
/
CALL add_table_column('dep_purchase_apply_entry', 'src_agg_apply_id', 'varchar(36)', '????????????????ID(UUID7)', NULL);
/
CALL add_table_column('dep_purchase_apply_entry', 'src_agg_bill_no', 'varchar(64)', '?????????????????', NULL);
/
CALL add_table_column('dep_purchase_apply_entry', 'purchase_bill_no', 'varchar(64)', '???????(?????)', NULL);
/
UPDATE dep_purchase_apply_entry e
INNER JOIN dep_purchase_apply p ON e.parent_id = p.id
SET e.purchase_bill_no = p.purchase_bill_no
WHERE (e.purchase_bill_no IS NULL OR TRIM(e.purchase_bill_no) = '')
  AND p.purchase_bill_no IS NOT NULL AND TRIM(p.purchase_bill_no) != '';
/

-- dep_purchase_apply_agg ???/?????????????????????????????
CALL add_table_column('dep_purchase_apply_agg', 'audit_by', 'varchar(64)', '???', NULL);
/
CALL add_table_column('dep_purchase_apply_agg', 'audit_date', 'datetime', '????????', NULL);
/
-- dep_purchase_apply_agg_entry
CALL add_table_column('dep_purchase_apply_agg_entry', 'warehouse_id', 'varchar(36)', '?????????ID(?????????????)', NULL);
/

-- fd_material
CALL add_table_column('fd_material', 'delete_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('fd_material', 'delete_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('fd_material', 'tenant_id', 'varchar(36)', '?????ID', NULL);
/
CALL add_table_column('fd_material', 'material_category_id', 'varchar(36)', '????????ID', NULL);
/

-- fd_material_category
CALL add_table_column('fd_material_category', 'delete_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('fd_material_category', 'delete_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('fd_material_category', 'tenant_id', 'varchar(36)', '?????ID', NULL);
/
CALL add_table_column('fd_material_category', 'parent_id', 'varchar(36)', '???????ID', NULL);
/
CALL add_table_column('fd_material_category', 'pinyin_code', 'varchar(64)', '?????????', NULL);
/

-- fd_supplier
CALL add_table_column('fd_supplier', 'delete_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('fd_supplier', 'delete_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('fd_supplier', 'tenant_id', 'varchar(36)', '?????ID', NULL);
/
CALL add_table_column('fd_supplier', 'his_id', 'varchar(128)', 'HIS???????ID', NULL);
/

-- ??????????????????? fd_supplier_change_log??????????? material/table.sql

-- fd_factory ????????
CALL add_table_column('fd_factory', 'tenant_id', 'varchar(36)', '?????ID', NULL);
/
CALL add_table_column('fd_factory', 'delete_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('fd_factory', 'delete_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('fd_factory', 'his_id', 'varchar(128)', 'HIS????????ID', NULL);
/

-- ???????????????????? fd_factory_change_log??????????? material/table.sql

-- fd_unit ???????
CALL add_table_column('fd_unit', 'tenant_id', 'varchar(36)', '?????ID', NULL);
/
CALL add_table_column('fd_unit', 'delete_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('fd_unit', 'delete_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('fd_unit', 'remark', 'varchar(500)', '???', NULL);
/

-- fd_location ??
CALL add_table_column('fd_location', 'tenant_id', 'varchar(36)', '?????ID', NULL);
/
CALL add_table_column('fd_location', 'delete_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('fd_location', 'delete_time', 'datetime', '????????????', NULL);
/
-- ?????????????????????????
CALL add_table_column('fd_location', 'zone_type', 'varchar(32)', '?????????PENDING_CHECK/QUALIFIED/UNQUALIFIED/RETURN/PENDING_SHIP', 'QUALIFIED');
/
CALL add_table_column('fd_location', 'shelf_code', 'varchar(64)', '???????', NULL);
/
CALL add_table_column('fd_location', 'layer_no', 'int', '???', NULL);
/
CALL add_table_column('fd_location', 'slot_no', 'int', '???', NULL);
/
CALL add_table_column('fd_location', 'pos_x', 'decimal(12,2)', '??X????', NULL);
/
CALL add_table_column('fd_location', 'pos_y', 'decimal(12,2)', '??Y????', NULL);
/
CALL add_table_column('fd_location', 'pos_z', 'decimal(12,2)', '???Z????', NULL);
/
CALL add_table_column('fd_location', 'capacity', 'decimal(18,4)', '????', NULL);
/
-- ??????????????????????????????????????
UPDATE fd_location SET zone_type = 'PENDING_CHECK'
WHERE (zone_type IS NULL OR zone_type = '') AND (location_name LIKE '%????%' OR location_name LIKE '%?????%');
/
UPDATE fd_location SET zone_type = 'UNQUALIFIED'
WHERE (zone_type IS NULL OR zone_type = '') AND (location_name LIKE '%????%' OR location_name LIKE '%????%');
/
UPDATE fd_location SET zone_type = 'RETURN'
WHERE (zone_type IS NULL OR zone_type = '') AND location_name LIKE '%????%';
/
UPDATE fd_location SET zone_type = 'PENDING_SHIP'
WHERE (zone_type IS NULL OR zone_type = '') AND (location_name LIKE '%????%' OR location_name LIKE '%???%');
/
UPDATE fd_location SET zone_type = 'QUALIFIED'
WHERE zone_type IS NULL OR zone_type = '';
/

-- fd_warehouse_category
CALL add_table_column('fd_warehouse_category', 'remark', 'varchar(512)', '???', NULL);
/
CALL add_table_column('fd_warehouse_category', 'delete_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('fd_warehouse_category', 'delete_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('fd_warehouse_category', 'tenant_id', 'varchar(36)', '?????ID', NULL);
/

-- gz_dep_apply
CALL add_table_column('gz_dep_apply', 'del_flag', 'int', '??????????', 0);
/
CALL add_table_column('gz_dep_apply', 'create_by', 'varchar(64)', '???????', NULL);
/
CALL add_table_column('gz_dep_apply', 'create_time', 'datetime', '??????????', NULL);
/
CALL add_table_column('gz_dep_apply', 'update_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('gz_dep_apply', 'update_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('gz_dep_apply', 'delete_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('gz_dep_apply', 'delete_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('gz_dep_apply', 'tenant_id', 'varchar(36)', '?????ID', NULL);
/

-- gz_dep_apply_entry
CALL add_table_column('gz_dep_apply_entry', 'del_flag', 'int', '??????????', 0);
/
CALL add_table_column('gz_dep_apply_entry', 'supplier_id', 'bigint', '???????ID', NULL);
/
CALL add_table_column('gz_dep_apply_entry', 'master_barcode', 'varchar(200)', '???', NULL);
/
CALL add_table_column('gz_dep_apply_entry', 'secondary_barcode', 'varchar(200)', '????', NULL);
/
CALL add_table_column('gz_dep_apply_entry', 'create_by', 'varchar(64)', '???????', NULL);
/
CALL add_table_column('gz_dep_apply_entry', 'create_time', 'datetime', '??????????', NULL);
/
CALL add_table_column('gz_dep_apply_entry', 'update_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('gz_dep_apply_entry', 'update_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('gz_dep_apply_entry', 'delete_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('gz_dep_apply_entry', 'delete_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('gz_dep_apply_entry', 'tenant_id', 'varchar(36)', '?????ID', NULL);
/

-- gz_depot_inventory?????? tenant_id ????????
CALL add_table_column('gz_depot_inventory', 'tenant_id', 'varchar(36)', '?????ID', NULL);
/
CALL add_table_column('gz_depot_inventory', 'del_flag', 'int', '??????????', 0);
/
CALL add_table_column('gz_depot_inventory', 'create_by', 'varchar(64)', '???????', NULL);
/
CALL add_table_column('gz_depot_inventory', 'create_time', 'datetime', '??????????', NULL);
/
CALL add_table_column('gz_depot_inventory', 'update_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('gz_depot_inventory', 'update_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('gz_depot_inventory', 'delete_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('gz_depot_inventory', 'delete_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('gz_depot_inventory', 'supplier_id', 'bigint', '???????ID', NULL);
/
CALL add_table_column('gz_depot_inventory', 'order_id', 'bigint', '?????ID', NULL);
/
CALL add_table_column('gz_depot_inventory', 'order_no', 'varchar(64)', '????????', NULL);
/
CALL add_table_column('gz_depot_inventory', 'order_entry_id', 'bigint', '??????????ID', NULL);
/
CALL add_table_column('gz_depot_inventory', 'inhospitalcode_list_id', 'bigint', '???????????ID', NULL);
/

-- gz_order_entry
CALL add_table_column('gz_order_entry', 'tenant_id', 'varchar(36)', '?????ID', NULL);
/
CALL add_table_column('gz_order_entry', 'del_flag', 'int', '??????????', 0);
/
CALL add_table_column('gz_order_entry', 'in_hospital_code', 'varchar(200)', '???????', NULL);
/
CALL add_table_column('gz_order_entry', 'create_by', 'varchar(64)', '???????', NULL);
/
CALL add_table_column('gz_order_entry', 'create_time', 'datetime', '??????????', NULL);
/
CALL add_table_column('gz_order_entry', 'update_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('gz_order_entry', 'update_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('gz_order_entry', 'delete_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('gz_order_entry', 'delete_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('gz_order_entry', 'supplier_id', 'bigint', '???????ID', NULL);
/

-- gz_order_entry_inhospitalcode_list
CALL add_table_column('gz_order_entry_inhospitalcode_list', 'batch_number', 'varchar(100)', '????', NULL);
/
CALL add_table_column('gz_order_entry_inhospitalcode_list', 'master_barcode', 'varchar(200)', '???', NULL);
/
CALL add_table_column('gz_order_entry_inhospitalcode_list', 'secondary_barcode', 'varchar(200)', '????', NULL);
/
CALL add_table_column('gz_order_entry_inhospitalcode_list', 'in_hospital_code', 'varchar(200)', '???????', NULL);
/
CALL add_table_column('gz_order_entry_inhospitalcode_list', 'warehouse_id', 'bigint', '????ID', NULL);
/
CALL add_table_column('gz_order_entry_inhospitalcode_list', 'supplier_id', 'bigint', '???????ID', NULL);
/
CALL add_table_column('gz_order_entry_inhospitalcode_list', 'del_flag', 'int', '??????????', 0);
/
CALL add_table_column('gz_order_entry_inhospitalcode_list', 'create_by', 'varchar(64)', '???????', NULL);
/
CALL add_table_column('gz_order_entry_inhospitalcode_list', 'create_time', 'datetime', '??????????', NULL);
/
CALL add_table_column('gz_order_entry_inhospitalcode_list', 'update_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('gz_order_entry_inhospitalcode_list', 'update_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('gz_order_entry_inhospitalcode_list', 'delete_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('gz_order_entry_inhospitalcode_list', 'delete_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('gz_order_entry_inhospitalcode_list', 'tenant_id', 'varchar(36)', '?????ID', NULL);
/

-- gz_patient_info
CALL add_table_column('gz_patient_info', 'del_flag', 'char(1)', '??????????', '0');
/
CALL add_table_column('gz_patient_info', 'create_by', 'varchar(64)', '???????', NULL);
/
CALL add_table_column('gz_patient_info', 'create_time', 'datetime', '??????????', NULL);
/
CALL add_table_column('gz_patient_info', 'update_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('gz_patient_info', 'update_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('gz_patient_info', 'delete_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('gz_patient_info', 'delete_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('gz_patient_info', 'tenant_id', 'varchar(36)', '?????ID', NULL);
/

-- gz_refund_goods
CALL add_table_column('gz_refund_goods', 'del_flag', 'int', '??????????', 0);
/
CALL add_table_column('gz_refund_goods', 'create_by', 'varchar(64)', '???????', NULL);
/
CALL add_table_column('gz_refund_goods', 'create_time', 'datetime', '??????????', NULL);
/
CALL add_table_column('gz_refund_goods', 'update_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('gz_refund_goods', 'update_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('gz_refund_goods', 'delete_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('gz_refund_goods', 'delete_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('gz_refund_goods', 'tenant_id', 'varchar(36)', '?????ID', NULL);
/

-- gz_refund_goods_entry
CALL add_table_column('gz_refund_goods_entry', 'del_flag', 'int', '??????????', 0);
/
CALL add_table_column('gz_refund_goods_entry', 'master_barcode', 'varchar(200)', '???', NULL);
/
CALL add_table_column('gz_refund_goods_entry', 'secondary_barcode', 'varchar(200)', '????', NULL);
/
CALL add_table_column('gz_refund_goods_entry', 'in_hospital_code', 'varchar(200)', '???????', NULL);
/
CALL add_table_column('gz_refund_goods_entry', 'create_by', 'varchar(64)', '???????', NULL);
/
CALL add_table_column('gz_refund_goods_entry', 'create_time', 'datetime', '??????????', NULL);
/
CALL add_table_column('gz_refund_goods_entry', 'update_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('gz_refund_goods_entry', 'update_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('gz_refund_goods_entry', 'delete_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('gz_refund_goods_entry', 'delete_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('gz_refund_goods_entry', 'tenant_id', 'varchar(36)', '?????ID', NULL);
/
CALL add_table_column('gz_refund_goods_entry', 'supplier_id', 'bigint', '???????ID', NULL);
/

-- gz_refund_stock
CALL add_table_column('gz_refund_stock', 'stock_no', 'varchar(64)', '????????(?????????)', NULL);
/
CALL add_table_column('gz_refund_stock', 'stock_date', 'datetime', '???????????(?????????)', NULL);
/
CALL add_table_column('gz_refund_stock', 'stock_status', 'int', '??????(?????????)', NULL);
/
CALL add_table_column('gz_refund_stock', 'stock_type', 'int', '????(?????????)', NULL);
/
CALL add_table_column('gz_refund_stock', 'master_barcode', 'varchar(200)', '???', NULL);
/
CALL add_table_column('gz_refund_stock', 'secondary_barcode', 'varchar(200)', '????', NULL);
/
CALL add_table_column('gz_refund_stock', 'create_by', 'varchar(64)', '???????', NULL);
/
CALL add_table_column('gz_refund_stock', 'create_time', 'datetime', '??????????', NULL);
/
CALL add_table_column('gz_refund_stock', 'update_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('gz_refund_stock', 'update_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('gz_refund_stock', 'delete_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('gz_refund_stock', 'delete_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('gz_refund_stock', 'tenant_id', 'varchar(36)', '?????ID', NULL);
/
-- ?? GzRefundGoodsMapper / table.sql ?????????????????? stock_* ??????? refund_* ?????
CALL add_table_column('gz_refund_stock', 'refund_no', 'varchar(64)', '????????', NULL);
/
CALL add_table_column('gz_refund_stock', 'refund_date', 'date', '???????????', NULL);
/
CALL add_table_column('gz_refund_stock', 'refund_status', 'int', '??????', NULL);
/
CALL add_table_column('gz_refund_stock', 'refund_type', 'int', '????', NULL);
/
UPDATE gz_refund_stock SET refund_no = stock_no WHERE (refund_no IS NULL OR refund_no = '') AND stock_no IS NOT NULL;
/
UPDATE gz_refund_stock SET refund_date = DATE(stock_date) WHERE refund_date IS NULL AND stock_date IS NOT NULL;
/
UPDATE gz_refund_stock SET refund_status = stock_status WHERE refund_status IS NULL AND stock_status IS NOT NULL;
/
UPDATE gz_refund_stock SET refund_type = stock_type WHERE refund_type IS NULL AND stock_type IS NOT NULL;
/
-- gz_refund_stock ??????? incremental ?????????????? table.sql / GzRefundGoodsMapper ???????
CALL add_table_column('gz_refund_stock', 'warehouse_id', 'bigint', '????ID', NULL);
/
CALL add_table_column('gz_refund_stock', 'department_id', 'bigint', '???ID', NULL);
/
CALL add_table_column('gz_refund_stock', 'audit_date', 'datetime', '????????', NULL);
/
CALL add_table_column('gz_refund_stock', 'audit_by', 'varchar(64)', '???', NULL);
/
CALL add_table_column('gz_refund_stock', 'remark', 'varchar(500)', '???', NULL);
/
CALL add_table_column('gz_refund_stock', 'del_flag', 'int', '??????????', 0);
/
UPDATE gz_refund_stock SET del_flag = 0 WHERE del_flag IS NULL;
/

-- gz_refund_stock_entry
CALL add_table_column('gz_refund_stock_entry', 'in_hospital_code', 'varchar(200)', '???????', NULL);
/
CALL add_table_column('gz_refund_stock_entry', 'create_by', 'varchar(64)', '???????', NULL);
/
CALL add_table_column('gz_refund_stock_entry', 'create_time', 'datetime', '??????????', NULL);
/
CALL add_table_column('gz_refund_stock_entry', 'update_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('gz_refund_stock_entry', 'update_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('gz_refund_stock_entry', 'delete_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('gz_refund_stock_entry', 'delete_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('gz_refund_stock_entry', 'tenant_id', 'varchar(36)', '?????ID', NULL);
/
CALL add_table_column('gz_refund_stock_entry', 'supplier_id', 'bigint', '???????ID', NULL);
/

-- ?????????gz_refund_stock_entry ???????????????????????? gz_refund_goods_entry?????????????????????CREATE IF NOT EXISTS ???????????????????????
ALTER TABLE `gz_refund_stock_entry` COMMENT = '????????????????';
/

-- gz_shipment
CALL add_table_column('gz_shipment', 'del_flag', 'int', '??????????', 0);
/
CALL add_table_column('gz_shipment', 'create_by', 'varchar(64)', '???????', NULL);
/
CALL add_table_column('gz_shipment', 'create_time', 'datetime', '??????????', NULL);
/
CALL add_table_column('gz_shipment', 'update_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('gz_shipment', 'update_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('gz_shipment', 'delete_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('gz_shipment', 'delete_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('gz_shipment', 'tenant_id', 'varchar(36)', '?????ID', NULL);
/
CALL add_table_column('gz_shipment', 'audit_by', 'varchar(64)', '???', NULL);
/

-- gz_shipment_entry
CALL add_table_column('gz_shipment_entry', 'del_flag', 'int', '??????????', 0);
/
CALL add_table_column('gz_shipment_entry', 'in_hospital_code', 'varchar(200)', '???????', NULL);
/
CALL add_table_column('gz_shipment_entry', 'create_by', 'varchar(64)', '???????', NULL);
/
CALL add_table_column('gz_shipment_entry', 'create_time', 'datetime', '??????????', NULL);
/
CALL add_table_column('gz_shipment_entry', 'update_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('gz_shipment_entry', 'update_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('gz_shipment_entry', 'delete_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('gz_shipment_entry', 'delete_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('gz_shipment_entry', 'tenant_id', 'varchar(36)', '?????ID', NULL);
/
CALL add_table_column('gz_shipment_entry', 'supplier_id', 'bigint', '???????ID', NULL);
/

-- gz_traceability
CALL add_table_column('gz_traceability', 'del_flag', 'int', '??????????', 0);
/
CALL add_table_column('gz_traceability', 'create_by', 'varchar(64)', '???????', NULL);
/
CALL add_table_column('gz_traceability', 'create_time', 'datetime', '??????????', NULL);
/
CALL add_table_column('gz_traceability', 'update_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('gz_traceability', 'update_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('gz_traceability', 'delete_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('gz_traceability', 'delete_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('gz_traceability', 'tenant_id', 'varchar(36)', '?????ID', NULL);
/

-- gz_traceability_entry
CALL add_table_column('gz_traceability_entry', 'del_flag', 'int', '??????????', 0);
/
CALL add_table_column('gz_traceability_entry', 'master_barcode', 'varchar(200)', '???', NULL);
/
CALL add_table_column('gz_traceability_entry', 'secondary_barcode', 'varchar(200)', '????', NULL);
/
CALL add_table_column('gz_traceability_entry', 'in_hospital_code', 'varchar(200)', '???????', NULL);
/
CALL add_table_column('gz_traceability_entry', 'create_by', 'varchar(64)', '???????', NULL);
/
CALL add_table_column('gz_traceability_entry', 'create_time', 'datetime', '??????????', NULL);
/
CALL add_table_column('gz_traceability_entry', 'update_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('gz_traceability_entry', 'update_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('gz_traceability_entry', 'delete_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('gz_traceability_entry', 'delete_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('gz_traceability_entry', 'tenant_id', 'varchar(36)', '?????ID', NULL);
/
CALL add_table_column('gz_traceability_entry', 'supplier_id', 'bigint', '???????ID', NULL);
/

-- his_hc_info
CALL add_table_column('his_hc_info', 'create_by', 'varchar(64)', '???????', NULL);
/
CALL add_table_column('his_hc_info', 'create_time', 'datetime', '??????????', NULL);
/
CALL add_table_column('his_hc_info', 'update_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('his_hc_info', 'update_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('his_hc_info', 'delete_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('his_hc_info', 'delete_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('his_hc_info', 'tenant_id', 'varchar(36)', '?????ID', NULL);
/

-- new_product_apply
CALL add_table_column('new_product_apply', 'update_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('new_product_apply', 'update_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('new_product_apply', 'delete_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('new_product_apply', 'delete_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('new_product_apply', 'tenant_id', 'varchar(36)', '?????ID', NULL);
/

-- new_product_apply_detail
CALL add_table_column('new_product_apply_detail', 'create_by', 'varchar(64)', '???????', NULL);
/
CALL add_table_column('new_product_apply_detail', 'create_time', 'datetime', '??????????', NULL);
/
CALL add_table_column('new_product_apply_detail', 'update_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('new_product_apply_detail', 'update_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('new_product_apply_detail', 'delete_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('new_product_apply_detail', 'delete_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('new_product_apply_detail', 'tenant_id', 'varchar(36)', '?????ID', NULL);
/

-- new_product_apply_entry
CALL add_table_column('new_product_apply_entry', 'update_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('new_product_apply_entry', 'update_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('new_product_apply_entry', 'delete_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('new_product_apply_entry', 'delete_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('new_product_apply_entry', 'tenant_id', 'varchar(36)', '?????ID', NULL);
/

-- purchase_order
CALL add_table_column('purchase_order', 'tenant_id', 'varchar(36)', '?????ID', NULL);
/
CALL add_table_column('purchase_order', 'delete_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('purchase_order', 'delete_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('purchase_order', 'plan_id', 'bigint(20)', '????????ID', NULL);
/

-- purchase_order_entry
CALL add_table_column('purchase_order_entry', 'create_by', 'varchar(64)', '???????', NULL);
/
CALL add_table_column('purchase_order_entry', 'create_time', 'datetime', '??????????', NULL);
/
CALL add_table_column('purchase_order_entry', 'update_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('purchase_order_entry', 'update_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('purchase_order_entry', 'delete_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('purchase_order_entry', 'delete_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('purchase_order_entry', 'tenant_id', 'varchar(36)', '?????ID', NULL);
/
CALL add_table_column('purchase_order_entry', 'plan_id', 'bigint(20)', '????????ID', NULL);
/
CALL add_table_column('purchase_order_entry', 'plan_no', 'varchar(64)', '???????', NULL);
/
CALL add_table_column('purchase_order_entry', 'plan_entry_id', 'bigint(20)', '???????????ID', NULL);
/

-- purchase_order???????? SCM ?????????????? scm.scm_order.spd_order_id / order_no ?????
CALL add_table_column('purchase_order', 'scm_order_id', 'bigint(20)', '????????????? scm_order.order_id????????????????????????', NULL);
/
CALL add_table_column('purchase_order', 'scm_order_no', 'varchar(64)', '???????? scm_order.order_no', NULL);
/
CALL add_table_column('purchase_order', 'push_status', 'char(1)', '???????????? 0????????? 1?????? 2??', '0');
/
CALL add_table_column('purchase_order', 'push_time', 'datetime', '????????????????????', NULL);
/
CALL add_table_column('purchase_order', 'push_error_msg', 'varchar(500)', '??????????????????????', NULL);
/
CALL add_table_column('purchase_order', 'scm_hospital_code', 'varchar(64)', '???????????????????????????????????????????????', NULL);
/
CALL add_table_column('purchase_order', 'scm_supplier_code', 'varchar(64)', '????????????????????????????????????????????????', NULL);
/
CALL add_table_column('purchase_order_entry', 'scm_order_detail_id', 'bigint(20)', '?????????????? scm_order_detail.detail_id', NULL);
/

-- purchase_plan
CALL add_table_column('purchase_plan', 'tenant_id', 'varchar(36)', '?????ID', NULL);
/
CALL add_table_column('purchase_plan', 'delete_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('purchase_plan', 'delete_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('purchase_plan', 'plan_entry_mode', 'varchar(20)', '?????????????????????1=??????????????? 2=????????????????????', '1');
/

-- purchase_plan_entry
CALL add_table_column('purchase_plan_entry', 'create_by', 'varchar(64)', '???????', NULL);
/
CALL add_table_column('purchase_plan_entry', 'create_time', 'datetime', '??????????', NULL);
/
CALL add_table_column('purchase_plan_entry', 'update_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('purchase_plan_entry', 'update_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('purchase_plan_entry', 'delete_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('purchase_plan_entry', 'delete_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('purchase_plan_entry', 'tenant_id', 'varchar(36)', '?????ID', NULL);
/
CALL add_table_column('purchase_plan_entry', 'supplier_id', 'bigint(20)', '???????ID????????????????????????????????????', NULL);
/
CALL add_table_column('purchase_plan_entry', 'apply_qty', 'decimal(20,4)', '???????????????????????????????????????', NULL);
/
CALL add_table_column('purchase_plan_entry', 'apply_department_id', 'bigint(20)', '???????ID?????????????????????????????????', NULL);
/

-- purchase_plan_entry_dep_apply
CALL add_table_column('purchase_plan_entry_dep_apply', 'dep_purchase_apply_id', 'bigint(20)', '????????ID', NULL);
/
CALL add_table_column('purchase_plan_entry_dep_apply', 'purchase_bill_no', 'varchar(64)', '???????', NULL);
/
CALL add_table_column('purchase_plan_entry_dep_apply', 'purchase_plan_id', 'bigint(20)', '??????????ID', NULL);
/
CALL add_table_column('purchase_plan_entry_dep_apply', 'plan_no', 'varchar(64)', '???????????', NULL);
/

-- sb_work_group????????? customer_id??????????????????
CALL add_table_column('sb_work_group', 'create_by', 'varchar(64)', '???????', NULL);
/
CALL add_table_column('sb_work_group', 'create_time', 'datetime', '??????????', NULL);
/
CALL add_table_column('sb_work_group', 'update_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('sb_work_group', 'update_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('sb_work_group', 'delete_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('sb_work_group', 'delete_time', 'datetime', '????????????', NULL);
/

-- stk_initial_import_entry??? tenant_id??
CALL add_table_column('stk_initial_import_entry', 'tenant_id', 'varchar(36)', '?????ID', NULL);
/

-- stk_io_profit_loss_entry??? tenant_id??
CALL add_table_column('stk_io_profit_loss_entry', 'tenant_id', 'varchar(36)', '?????ID', NULL);
/
CALL add_table_column('stk_io_profit_loss_entry', 'create_by', 'varchar(64)', '???????', NULL);
/
CALL add_table_column('stk_io_profit_loss_entry', 'create_time', 'datetime', '??????????', NULL);
/
CALL add_table_column('stk_io_profit_loss_entry', 'update_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('stk_io_profit_loss_entry', 'update_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('stk_io_profit_loss_entry', 'delete_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('stk_io_profit_loss_entry', 'delete_time', 'datetime', '????????????', NULL);
/
/* stk_io_profit_loss_entry???? material/table.sql ?????????? create ??????????????????????? */
CALL add_table_column('stk_io_profit_loss_entry', 'paren_id', 'bigint', '??????ID', NULL);
/
CALL add_table_column('stk_io_profit_loss_entry', 'stocktaking_entry_id', 'bigint', '?????????????ID', NULL);
/
CALL add_table_column('stk_io_profit_loss_entry', 'kc_no', 'bigint', '?????????id', NULL);
/
CALL add_table_column('stk_io_profit_loss_entry', 'material_id', 'bigint', '????ID', NULL);
/
CALL add_table_column('stk_io_profit_loss_entry', 'batch_no', 'varchar(100)', '?????', NULL);
/
CALL add_table_column('stk_io_profit_loss_entry', 'batch_number', 'varchar(100)', '????', NULL);
/
CALL add_table_column('stk_io_profit_loss_entry', 'book_qty', 'decimal(18,6)', '????????', NULL);
/
CALL add_table_column('stk_io_profit_loss_entry', 'stock_qty', 'decimal(18,6)', '????????????', NULL);
/
CALL add_table_column('stk_io_profit_loss_entry', 'profit_qty', 'decimal(18,6)', '??????????', NULL);
/
CALL add_table_column('stk_io_profit_loss_entry', 'unit_price', 'decimal(18,6)', '???', NULL);
/
CALL add_table_column('stk_io_profit_loss_entry', 'profit_amount', 'decimal(18,6)', '????????', NULL);
/
CALL add_table_column('stk_io_profit_loss_entry', 'begin_time', 'date', '??????????', NULL);
/
CALL add_table_column('stk_io_profit_loss_entry', 'end_time', 'date', '?????????', NULL);
/
CALL add_table_column('stk_io_profit_loss_entry', 'del_flag', 'int', '??????????', 0);
/

-- stk_io_stocktaking_entry??? tenant_id??
CALL add_table_column('stk_io_stocktaking_entry', 'tenant_id', 'varchar(36)', '?????ID', NULL);
/
CALL add_table_column('stk_io_stocktaking_entry', 'create_by', 'varchar(64)', '???????', NULL);
/
CALL add_table_column('stk_io_stocktaking_entry', 'create_time', 'datetime', '??????????', NULL);
/
CALL add_table_column('stk_io_stocktaking_entry', 'update_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('stk_io_stocktaking_entry', 'update_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('stk_io_stocktaking_entry', 'delete_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('stk_io_stocktaking_entry', 'delete_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('stk_io_stocktaking_entry', 'supplier_id', 'bigint', '???????????????ID????????????????', NULL);
/
CALL add_table_column('stk_io_stocktaking_entry', 'return_warehouse_id', 'bigint', '??????/?????????ID', NULL);
/
/* stk_io_stocktaking_entry????????/????/???????? material/table.sql ?? */
CALL add_table_column('stk_io_stocktaking_entry', 'kc_no', 'bigint', '?????????id', NULL);
/
CALL add_table_column('stk_io_stocktaking_entry', 'dep_inventory_id', 'varchar(64)', '????????????id(stk_dep_inventory.id)', NULL);
/
CALL add_table_column('stk_io_stocktaking_entry', 'stock_qty', 'decimal(18,6)', '????????????', NULL);
/
CALL add_table_column('stk_io_stocktaking_entry', 'profit_qty', 'decimal(18,6)', '??????????', NULL);
/
CALL add_table_column('stk_io_stocktaking_entry', 'profit_loss_flag', 'varchar(16)', '????????(PROFIT/LOSS/EQUAL)', NULL);
/
CALL add_table_column('stk_io_stocktaking_entry', 'stock_amount', 'decimal(18,6)', '??????????', NULL);
/
CALL add_table_column('stk_io_stocktaking_entry', 'profit_amount', 'decimal(18,6)', '????????', NULL);
/
CALL add_table_column('stk_io_stocktaking_entry', 'batch_number', 'varchar(100)', '????', NULL);
/
CALL add_table_column('stk_io_stocktaking_entry', 'begin_time', 'date', '??????????', NULL);
/
CALL add_table_column('stk_io_stocktaking_entry', 'end_time', 'date', '?????????', NULL);
/

-- sys_dept???????????????????????????????? tenant_id??
CALL add_table_column('sys_dept', 'tenant_id', 'varchar(36)', '?????ID', NULL);
/
CALL add_table_column('sys_dept', 'delete_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('sys_dept', 'delete_time', 'datetime', '????????????', NULL);
/

-- sys_logininfor
CALL add_table_column('sys_logininfor', 'tenant_id', 'varchar(36)', '?????ID', NULL);
/

-- sys_notice
CALL add_table_column('sys_notice', 'tenant_id', 'varchar(36)', '?????ID', NULL);
/
CALL add_table_column('sys_notice', 'create_by', 'varchar(64)', '???????', NULL);
/
CALL add_table_column('sys_notice', 'create_time', 'datetime', '??????????', NULL);
/
CALL add_table_column('sys_notice', 'update_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('sys_notice', 'update_time', 'datetime', '????????????', NULL);
/

-- sys_oper_log
CALL add_table_column('sys_oper_log', 'tenant_id', 'varchar(36)', '?????ID', NULL);
/

-- sys_post?????? tenant_id ????????
CALL add_table_column('sys_post', 'tenant_id', 'varchar(36)', '?????ID', NULL);
/
CALL add_table_column('sys_post', 'delete_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('sys_post', 'delete_time', 'datetime', '????????????', NULL);
/

-- sys_sheet_id
CALL add_table_column('sys_sheet_id', 'create_by', 'varchar(64)', '???????', NULL);
/
CALL add_table_column('sys_sheet_id', 'create_time', 'datetime', '??????????', NULL);
/
CALL add_table_column('sys_sheet_id', 'update_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('sys_sheet_id', 'update_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('sys_sheet_id', 'delete_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('sys_sheet_id', 'delete_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('sys_sheet_id', 'tenant_id', 'varchar(36)', '?????ID', NULL);
/

-- sys_user_department
CALL add_table_column('sys_user_department', 'tenant_id', 'varchar(36)', '?????ID(??sys_user.customer_id)', NULL);
/
CALL add_table_column('sys_user_department', 'create_by', 'varchar(64)', '???????', NULL);
/
CALL add_table_column('sys_user_department', 'create_time', 'datetime', '??????????', NULL);
/

-- ========== ????????????? tenant_id?????????????==========
/* sys_user_department??????? sys_user.customer_id?????? fd_department.tenant_id */
UPDATE sys_user_department ud
INNER JOIN sys_user u ON u.user_id = ud.user_id
SET ud.tenant_id = u.customer_id
WHERE (ud.tenant_id IS NULL OR ud.tenant_id = '')
  AND u.customer_id IS NOT NULL AND TRIM(u.customer_id) != '';
/
UPDATE sys_user_department ud
INNER JOIN fd_department d ON d.id = ud.department_id
SET ud.tenant_id = d.tenant_id
WHERE (ud.tenant_id IS NULL OR ud.tenant_id = '')
  AND d.tenant_id IS NOT NULL AND TRIM(d.tenant_id) != '';
/
/* sys_post_department??????? sys_post.tenant_id?????? fd_department.tenant_id */
UPDATE sys_post_department pd
INNER JOIN sys_post p ON p.post_id = pd.post_id
SET pd.tenant_id = p.tenant_id
WHERE (pd.tenant_id IS NULL OR pd.tenant_id = '')
  AND p.tenant_id IS NOT NULL AND TRIM(p.tenant_id) != '';
/
UPDATE sys_post_department pd
INNER JOIN fd_department d ON d.id = pd.department_id
SET pd.tenant_id = d.tenant_id
WHERE (pd.tenant_id IS NULL OR pd.tenant_id = '')
  AND d.tenant_id IS NOT NULL AND TRIM(d.tenant_id) != '';
/

-- sys_menu???????????????1=???????????????????????????
CALL add_table_column('sys_menu', 'is_platform', 'char(1)', '?????????????0? 1?????', '0');
/
-- sys_menu???????????????????????????/super/super_01 ???????????? sb_menu.default_open_to_customer??
CALL add_table_column('sys_menu', 'default_open_to_customer', 'char(1)', '???????????????????0? 1?????', '0');
/

-- ??????????????????????????????????????????????????????????????????????????????????????????????
-- UPDATE sys_menu m
-- INNER JOIN (
--   WITH RECURSIVE tree AS (
--     SELECT menu_id FROM sys_menu WHERE menu_name = '?????'
--     UNION ALL
--     SELECT m2.menu_id FROM sys_menu m2 INNER JOIN tree t ON m2.parent_id = t.menu_id
--   )
--   SELECT menu_id FROM tree
-- ) x ON m.menu_id = x.menu_id
-- SET m.default_open_to_customer = '1'
-- WHERE (m.is_platform IS NULL OR m.is_platform != '1') AND IFNULL(m.status,'0') = '0';

-- sys_user_menu
CALL add_table_column('sys_user_menu', 'tenant_id', 'varchar(36)', '?????ID', NULL);
/
CALL add_table_column('sys_user_menu', 'create_by', 'varchar(64)', '???????', NULL);
/
CALL add_table_column('sys_user_menu', 'create_time', 'datetime', '??????????', NULL);
/

-- sys_user_post?????? create_* ??????????
CALL add_table_column('sys_user_post', 'tenant_id', 'varchar(36)', '?????ID', NULL);
/

-- sys_user_role??????????????? customer_id?????? tenant_id ????????????????? tenant_id ?????????
CALL add_table_column('sys_user_role', 'tenant_id', 'varchar(36)', '?????ID', NULL);
/
CALL add_table_column('sys_user_role', 'create_by', 'varchar(64)', '???????', NULL);
/
CALL add_table_column('sys_user_role', 'create_time', 'datetime', '??????????', NULL);
/

-- sys_user_warehouse
CALL add_table_column('sys_user_warehouse', 'tenant_id', 'varchar(36)', '?????ID(??sys_user.customer_id)', NULL);
/
CALL add_table_column('sys_user_warehouse', 'create_by', 'varchar(64)', '???????', NULL);
/
CALL add_table_column('sys_user_warehouse', 'create_time', 'datetime', '??????????', NULL);
/

-- ========== ?????????????? tenant_id?????????????==========
/* sys_user_warehouse??????? sys_user.customer_id?????? fd_warehouse.tenant_id */
UPDATE sys_user_warehouse uw
INNER JOIN sys_user u ON u.user_id = uw.user_id
SET uw.tenant_id = u.customer_id
WHERE (uw.tenant_id IS NULL OR uw.tenant_id = '')
  AND u.customer_id IS NOT NULL AND TRIM(u.customer_id) != '';
/
UPDATE sys_user_warehouse uw
INNER JOIN fd_warehouse w ON w.id = uw.warehouse_id
SET uw.tenant_id = w.tenant_id
WHERE (uw.tenant_id IS NULL OR uw.tenant_id = '')
  AND w.tenant_id IS NOT NULL AND TRIM(w.tenant_id) != '';
/
/* sys_post_warehouse??????? sys_post.tenant_id?????? fd_warehouse.tenant_id */
UPDATE sys_post_warehouse pw
INNER JOIN sys_post p ON p.post_id = pw.post_id
SET pw.tenant_id = p.tenant_id
WHERE (pw.tenant_id IS NULL OR pw.tenant_id = '')
  AND p.tenant_id IS NOT NULL AND TRIM(p.tenant_id) != '';
/
UPDATE sys_post_warehouse pw
INNER JOIN fd_warehouse w ON w.id = pw.warehouse_id
SET pw.tenant_id = w.tenant_id
WHERE (pw.tenant_id IS NULL OR pw.tenant_id = '')
  AND w.tenant_id IS NOT NULL AND TRIM(w.tenant_id) != '';
/


CALL add_table_column('stk_dep_inventory', 'del_flag', 'int', '??????????', '0');
/
CALL add_table_column('stk_dep_inventory', 'delete_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('stk_dep_inventory', 'delete_time', 'datetime', '????????????', NULL);
/


CALL add_table_column('stk_inventory', 'del_flag', 'int', '??????????', '0');
/
CALL add_table_column('stk_inventory', 'delete_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('stk_inventory', 'delete_time', 'datetime', '????????????', NULL);
/

-- ???????????????????????????? table.sql ??????????? IF NOT EXISTS ??????????????? StkInventoryMapper.decreaseStkInventoryQty ?????????
CALL add_table_column('stk_inventory', 'create_by', 'varchar(64)', '???????', '');
/
CALL add_table_column('stk_inventory', 'create_time', 'datetime', '??????????', NULL);
/
CALL add_table_column('stk_inventory', 'update_by', 'varchar(64)', '?????????', '');
/
CALL add_table_column('stk_inventory', 'update_time', 'datetime', '????????????', NULL);
/

-- ??????????HIS/????????????????????aspt ????????????????? 128 ?? varchar(100) ?????????
CALL add_table_column('stk_inventory', 'his_id', 'varchar(128)', 'HIS/???????????????????????????', NULL);
/

-- ???????????????????????????????????????????????? BaseEntity??????????? stk_inventory ????
CALL add_table_column('stk_dep_inventory', 'create_by', 'varchar(64)', '???????', '');
/
CALL add_table_column('stk_dep_inventory', 'create_time', 'datetime', '??????????', NULL);
/
CALL add_table_column('stk_dep_inventory', 'update_by', 'varchar(64)', '?????????', '');
/
CALL add_table_column('stk_dep_inventory', 'update_time', 'datetime', '????????????', NULL);
/

-- ?????????????? table.sql ??????????/???????????????????????????????????????????????????????????????????
ALTER TABLE `stk_inventory`
  MODIFY COLUMN `qty` decimal(18,6) DEFAULT NULL COMMENT '??????????',
  MODIFY COLUMN `unit_price` decimal(18,6) DEFAULT NULL COMMENT '???',
  MODIFY COLUMN `amt` decimal(18,6) DEFAULT NULL COMMENT '????',
  MODIFY COLUMN `material_date` datetime DEFAULT NULL COMMENT '??????????',
  MODIFY COLUMN `warehouse_date` datetime DEFAULT NULL COMMENT '???????????',
  MODIFY COLUMN `begin_time` datetime DEFAULT NULL COMMENT '??????????',
  MODIFY COLUMN `end_time` datetime DEFAULT NULL COMMENT '?????????',
  MODIFY COLUMN `receipt_order_no` varchar(100) DEFAULT NULL COMMENT '????????',
  MODIFY COLUMN `kc_no` bigint DEFAULT NULL COMMENT '????????????id????????',
  MODIFY COLUMN `batch_no` varchar(100) DEFAULT NULL COMMENT '??????????',
  MODIFY COLUMN `batch_number` varchar(100) DEFAULT NULL COMMENT '????',
  MODIFY COLUMN `material_no` varchar(100) DEFAULT NULL COMMENT '?????????';
/

ALTER TABLE `stk_dep_inventory`
  MODIFY COLUMN `qty` decimal(18,6) DEFAULT NULL COMMENT '??????',
  MODIFY COLUMN `unit_price` decimal(18,6) DEFAULT NULL COMMENT '???',
  MODIFY COLUMN `amt` decimal(18,6) DEFAULT NULL COMMENT '????',
  MODIFY COLUMN `material_date` datetime DEFAULT NULL COMMENT '??????????',
  MODIFY COLUMN `warehouse_date` datetime DEFAULT NULL COMMENT '???????????',
  MODIFY COLUMN `supplier_id` varchar(100) DEFAULT NULL COMMENT '???????ID????????????????????????????????????',
  MODIFY COLUMN `begin_time` datetime DEFAULT NULL COMMENT '??????????',
  MODIFY COLUMN `end_time` datetime DEFAULT NULL COMMENT '?????????',
  MODIFY COLUMN `material_no` varchar(100) DEFAULT NULL COMMENT '?????????',
  MODIFY COLUMN `batch_no` varchar(100) DEFAULT NULL COMMENT '?????',
  MODIFY COLUMN `batch_number` varchar(100) DEFAULT NULL COMMENT '????',
  MODIFY COLUMN `bill_no` varchar(100) DEFAULT NULL COMMENT '????',
  MODIFY COLUMN `out_order_no` varchar(100) DEFAULT NULL COMMENT '????????',
  MODIFY COLUMN `kc_no` bigint DEFAULT NULL COMMENT '????????????????? stk_inventory.id????????';
/

-- ????????????? stk_io_bill_entry??del_flag ?????????????? 0??????/??????????? batch insert ????????? NULL??
UPDATE stk_io_bill_entry SET del_flag = 0 WHERE del_flag IS NULL;
/
ALTER TABLE `stk_io_bill_entry`
  MODIFY COLUMN `del_flag` int NOT NULL DEFAULT 0 COMMENT '????????????0?? 1????????';
/

-- ????????????? stk_io_bill_entry????????????/??????????????? table.sql ???????kc_no ????????????????
CALL add_table_column('stk_io_bill_entry', 'stk_inventory_id', 'bigint', '????????????????? stk_inventory.id', NULL);
/
CALL add_table_column('stk_io_bill_entry', 'dep_inventory_id', 'bigint', '???????????????? stk_dep_inventory.id', NULL);
/
ALTER TABLE `stk_io_bill_entry` MODIFY COLUMN `kc_no` bigint DEFAULT NULL COMMENT '????????????? dep_inventory_id ????????????????????????????????????id???? stk_inventory_id/dep_inventory_id ????';
/
UPDATE stk_io_bill_entry e INNER JOIN stk_io_bill p ON e.paren_id = p.id AND p.bill_type = 101
SET e.stk_inventory_id = e.kc_no
WHERE e.kc_no IS NOT NULL AND e.stk_inventory_id IS NULL;
/
UPDATE stk_io_bill_entry e INNER JOIN stk_io_bill p ON e.paren_id = p.id AND p.bill_type = 201
INNER JOIN stk_dep_inventory d ON d.id = e.kc_no
SET e.dep_inventory_id = d.id
WHERE e.kc_no IS NOT NULL AND e.dep_inventory_id IS NULL;
/
UPDATE stk_io_bill_entry e INNER JOIN stk_io_bill p ON e.paren_id = p.id AND p.bill_type = 201
INNER JOIN stk_inventory w ON w.id = e.kc_no
SET e.stk_inventory_id = w.id
WHERE e.kc_no IS NOT NULL AND e.stk_inventory_id IS NULL
  AND NOT EXISTS (SELECT 1 FROM stk_dep_inventory d WHERE d.id = e.kc_no);
/
UPDATE stk_io_bill_entry e INNER JOIN stk_io_bill p ON e.paren_id = p.id AND p.bill_type = 401
INNER JOIN stk_dep_inventory d ON d.id = e.kc_no
SET e.dep_inventory_id = d.id
WHERE e.kc_no IS NOT NULL AND e.dep_inventory_id IS NULL;
/

-- ???????????? tenant_id???????????????
CALL add_table_column('fd_department_change_log', 'tenant_id', 'varchar(36)', '?????ID(??sb_customer.customer_id)', NULL);
/
CALL add_table_column('fd_supplier_change_log', 'tenant_id', 'varchar(36)', '?????ID(??sb_customer.customer_id)', NULL);
/
CALL add_table_column('fd_factory_change_log', 'tenant_id', 'varchar(36)', '?????ID(??sb_customer.customer_id)', NULL);
/

-- ????????????? tenant_id
CALL add_table_column('gz_dep_inventory', 'tenant_id', 'varchar(36)', '?????ID(??sb_customer.customer_id)', NULL);
/
CALL add_table_column('gz_dep_inventory', 'del_flag', 'int', '??????????', 0);
/
CALL add_table_column('gz_dep_inventory', 'master_barcode', 'varchar(200)', '???', NULL);
/
CALL add_table_column('gz_dep_inventory', 'secondary_barcode', 'varchar(200)', '????', NULL);
/
CALL add_table_column('gz_dep_inventory', 'supplier_id', 'bigint', '???????ID', NULL);
/
CALL add_table_column('gz_dep_inventory', 'delete_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('gz_dep_inventory', 'delete_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('gz_dep_inventory', 'create_by', 'varchar(64)', '???????', NULL);
/
CALL add_table_column('gz_dep_inventory', 'create_time', 'datetime', '??????????', NULL);
/
CALL add_table_column('gz_dep_inventory', 'update_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('gz_dep_inventory', 'update_time', 'datetime', '????????????', NULL);
/

-- ???????????????????? tenant_id
CALL add_table_column('t_hc_ks_xh_entry', 'tenant_id', 'varchar(36)', '?????ID(??sb_customer.customer_id)', NULL);
/

-- ??????????????? fd_department_change_log??????????? material/table.sql

ALTER TABLE purchase_plan MODIFY COLUMN plan_status char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT '1' NOT NULL COMMENT '????????????0?????1???? 2??? 3?????? 4???????';
/

-- ????????????????????????????????????? 0.025 ? decimal(15,2) ????? 0.03??
ALTER TABLE `purchase_plan`
  MODIFY COLUMN `total_amount` decimal(18,6) DEFAULT 0.000000 COMMENT '???????';
/
ALTER TABLE `purchase_plan_entry`
  MODIFY COLUMN `price` decimal(18,6) DEFAULT 0.000000 COMMENT '???',
  MODIFY COLUMN `amt` decimal(18,6) DEFAULT 0.000000 COMMENT '????';
/

-- ???????????????????/????????????
ALTER TABLE `purchase_order`
  MODIFY COLUMN `total_amount` decimal(18,6) DEFAULT 0.000000 COMMENT '???????';
/
ALTER TABLE `purchase_order_entry`
  MODIFY COLUMN `unit_price` decimal(18,6) DEFAULT 0.000000 COMMENT '???',
  MODIFY COLUMN `total_amount` decimal(18,6) DEFAULT 0.000000 COMMENT '????';
/

-- ????????/?????????? 0.025 ?? 0.03??????????????
ALTER TABLE `stk_io_bill_entry`
  MODIFY COLUMN `unit_price` decimal(18,6) DEFAULT NULL COMMENT '??',
  MODIFY COLUMN `qty` decimal(18,6) DEFAULT NULL COMMENT '??',
  MODIFY COLUMN `price` decimal(18,6) DEFAULT NULL COMMENT '??',
  MODIFY COLUMN `amt` decimal(18,6) DEFAULT NULL COMMENT '??';
/

-- ????????????????/??????? stk_profit_loss_pending??????????? material/table.sql

-- ========== sys_print_setting????????? tenant_id ???????????????? table.sql ????????? idx_tenant_bill??==========
CALL add_table_column('sys_print_setting', 'tenant_id', 'varchar(64)', '?????/????ID??NULL????????????', NULL);
/
-- SqlInitRunner ??????????? execute??????????????????????????????????????????????????????????????????
SET @idx_ps_exists := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'sys_print_setting' AND index_name = 'idx_tenant_bill'
);
/
SET @sql_ps_idx := IF(@idx_ps_exists = 0,
  'CREATE INDEX idx_tenant_bill ON sys_print_setting (tenant_id, bill_type)',
  'SELECT 1');
/
PREPARE stmt_ps_idx FROM @sql_ps_idx;
/
EXECUTE stmt_ps_idx;
/
DEALLOCATE PREPARE stmt_ps_idx;
/

-- ========== ??????????????????????????????????????????? ==========
-- 1) sys_menu???? default_open_to_customer=1??????????/??????????????????????? hc_customer_menu??
UPDATE sys_menu
SET default_open_to_customer = '1',
    update_time = NOW()
WHERE IFNULL(status, '0') = '0'
  AND (is_platform IS NULL OR is_platform != '1')
  AND perms IN (
    'foundation:depart:import',
    'foundation:supplier:import',
    'foundation:factory:import',
    'foundation:warehouseCategory:import',
    'foundation:financeCategory:import',
    'foundation:material:import',
    'system:user:import'
  );
/

-- 2) ??????????????????????????????????????????????????????????????????????????
INSERT INTO hc_customer_menu (tenant_id, menu_id, status, is_enabled, create_by, create_time)
SELECT c.customer_id, m.menu_id, '0', '1', 'admin', NOW()
FROM sb_customer c
JOIN sys_menu m
  ON m.perms IN (
    'foundation:depart:import',
    'foundation:supplier:import',
    'foundation:factory:import',
    'foundation:warehouseCategory:import',
    'foundation:financeCategory:import',
    'foundation:material:import',
    'system:user:import'
  )
  AND IFNULL(m.status, '0') = '0'
  AND (m.is_platform IS NULL OR m.is_platform != '1')
WHERE IFNULL(c.hc_status, '0') = '0'
  AND NOT EXISTS (
    SELECT 1
    FROM hc_customer_menu h
    WHERE h.tenant_id = c.customer_id
      AND h.menu_id = m.menu_id
  );
/

-- ========== ????????????????????????????????????==========
-- ??????????wh_warehouse_apply???wh_warehouse_apply_entry???wh_wh_apply_ck_entry_ref ? material/table.sql
-- ??????????????????????????/????????????????????? CALL ???????????????????????
CALL add_table_column('wh_warehouse_apply', 'void_whole_flag', 'int NOT NULL DEFAULT 0', '???????????0? 1???', '0');
/
CALL add_table_column('wh_warehouse_apply', 'void_whole_by', 'varchar(64)', '??????????', NULL);
/
CALL add_table_column('wh_warehouse_apply', 'void_whole_time', 'datetime', '???????????????', NULL);
/
CALL add_table_column('wh_warehouse_apply', 'void_whole_reason', 'varchar(500)', '???????????????', NULL);
/

CALL add_table_column('wh_warehouse_apply_entry', 'line_void_status', 'int NOT NULL DEFAULT 0', '?????????????????0?? 1?????', '0');
/
CALL add_table_column('wh_warehouse_apply_entry', 'line_void_qty', 'decimal(18,6) NOT NULL DEFAULT 0', '????????????', '0');
/
CALL add_table_column('wh_warehouse_apply_entry', 'line_void_by', 'varchar(64)', '???????????????', NULL);
/
CALL add_table_column('wh_warehouse_apply_entry', 'line_void_time', 'datetime', '???????????????', NULL);
/
CALL add_table_column('wh_warehouse_apply_entry', 'line_void_reason', 'varchar(500)', '???????????????', NULL);
/

-- wh_wh_apply_ck_entry_ref???????????????????????? material/table.sql??????????????????????? table.sql ??? CREATE TABLE ?
/

-- ========== ?????????????????????dep_pur_apply_ck_entry_ref????????????????????????==========
CALL add_table_column('dep_purchase_apply', 'void_whole_flag', 'int NOT NULL DEFAULT 0', '???????????0? 1???', '0');
/
CALL add_table_column('dep_purchase_apply', 'void_whole_by', 'varchar(64)', '??????????', NULL);
/
CALL add_table_column('dep_purchase_apply', 'void_whole_time', 'datetime', '???????????????', NULL);
/
CALL add_table_column('dep_purchase_apply', 'void_whole_reason', 'varchar(500)', '???????????????', NULL);
/
CALL add_table_column('dep_purchase_apply_entry', 'line_void_status', 'int NOT NULL DEFAULT 0', '?????????????????0?? 1?????', '0');
/
CALL add_table_column('dep_purchase_apply_entry', 'line_void_qty', 'decimal(18,6) NOT NULL DEFAULT 0', '????????????', '0');
/
CALL add_table_column('dep_purchase_apply_entry', 'line_void_by', 'varchar(64)', '???????????????', NULL);
/
CALL add_table_column('dep_purchase_apply_entry', 'line_void_time', 'datetime', '???????????????', NULL);
/
CALL add_table_column('dep_purchase_apply_entry', 'line_void_reason', 'varchar(500)', '???????????????', NULL);
/
-- dep_pur_apply_ck_entry_ref ????????? material/table.sql??????????????????????? table.sql ??? CREATE TABLE ?
/
CALL add_table_column('stk_io_bill', 'dep_purchase_apply_id', 'bigint', '?????????ID??dep_purchase_apply.id??', NULL);
/
CALL add_table_column('stk_io_bill', 'dep_purchase_apply_bill_no', 'varchar(64)', '???????????????????', NULL);
/
CALL add_table_column('stk_io_bill', 'recipient_name', 'varchar(64)', '领用人姓名', NULL);
/
CALL add_table_column('stk_io_bill_entry', 'dep_pur_apply_entry_id', 'bigint', '????????????ID?????????????????????', NULL);
/

CALL add_table_column('gz_order', 'apply_department_id', 'bigint', '???????ID????????????', NULL);
/
CALL add_table_column('gz_order', 'shipment_ref_status', 'int', '????????????????0???1??????2??????(??????????101)', 0);
/
CALL add_table_column('gz_shipment', 'ref_acceptance_id', 'varchar(36)', '????????????????????ID??varchar36??????????????????????', NULL);
/
-- ?????????????? bigint ?????????? varchar(36)???????????????????????????????????
SET @ref_acc_col_type := (
  SELECT DATA_TYPE FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'gz_shipment' AND COLUMN_NAME = 'ref_acceptance_id'
  LIMIT 1
);
/
SET @ref_acc_ddl := IF(@ref_acc_col_type = 'bigint',
  'ALTER TABLE gz_shipment MODIFY COLUMN ref_acceptance_id varchar(36) DEFAULT NULL COMMENT ''????????????????????ID??varchar36??????????????????????''',
  'SELECT 1');
/
PREPARE stmt_ref_acc FROM @ref_acc_ddl;
/
EXECUTE stmt_ref_acc;
/
DEALLOCATE PREPARE stmt_ref_acc;
/

-- ???????????????????GZ_SHIPMENT ????src_barcode_line_id ??????????????
SET @idx_exists := (
  SELECT COUNT(1) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'gz_order_entry_code_ref' AND index_name = 'uk_gz_code_ref_barcode_kind'
);
/
SET @ddl := IF(@idx_exists = 0,
  'ALTER TABLE gz_order_entry_code_ref ADD UNIQUE INDEX uk_gz_code_ref_barcode_kind (src_barcode_line_id, tgt_bill_kind)',
  'SELECT 1');
/
PREPARE stmt_gz_code_ref FROM @ddl;
/
EXECUTE stmt_gz_code_ref;
/
DEALLOCATE PREPARE stmt_gz_code_ref;
/

-- gz_order_entry_code_ref / gz_shipment_entry_ref / gz_refund_goods_entry_ref ????????? material/table.sql
/

INSERT INTO sys_menu(menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT '????????????', COALESCE((SELECT parent_id FROM sys_menu WHERE perms = 'gzOrder:apply:list' LIMIT 1), 0), 90, '#', '', 1, 0, 'F', '0', '0', 'gz:refDoc:query', '#', 'admin', NOW(), '???????????????/?????????????????'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms = 'gz:refDoc:query');
/

-- sys_his_external_db ???????????? material/table.sql
/

-- ========== HIS ?????????????? / ???? / ???????????????????==========
-- ??????????????? material/table.sql ?????? his_* ?? his_mirror_consume_link????????????? CREATE ???????????? CALL???
-- ??????HIS ????/??????????????????????????????????????????????????????????????????????????????????????????????????????????????????????
CALL add_table_column('his_charge_item_mirror', 'referred_code', 'varchar(64)', '??????????????????????????', NULL);
/
CALL add_table_column('his_charge_item_mirror', 'value_level', 'char(1)', '??????????????????????1????? 2?????', '2');
/
CALL add_table_column('his_inpatient_charge_mirror', 'id', 'varchar(36) NOT NULL', '????UUID', NULL);
/
CALL add_table_column('his_inpatient_charge_mirror', 'tenant_id', 'varchar(36) NOT NULL', '?????ID', NULL);
/
CALL add_table_column('his_inpatient_charge_mirror', 'fetch_batch_id', 'varchar(36)', '?????????ID', NULL);
/
CALL add_table_column('his_inpatient_charge_mirror', 'his_inpatient_charge_id', 'varchar(32) NOT NULL', 'HIS???????????????', NULL);
/
CALL add_table_column('his_inpatient_charge_mirror', 'his_inpatient_charge_id_tf', 'varchar(32)', '??????????????????????ID', NULL);
/
CALL add_table_column('his_inpatient_charge_mirror', 'patient_id', 'varchar(32)', '??????ID', NULL);
/
CALL add_table_column('his_inpatient_charge_mirror', 'patient_name', 'varchar(128)', '?????????', NULL);
/
CALL add_table_column('his_inpatient_charge_mirror', 'patient_sex', 'varchar(16)', '????????????', NULL);
/
CALL add_table_column('his_inpatient_charge_mirror', 'inpatient_no', 'varchar(64)', '?????', NULL);
/
CALL add_table_column('his_inpatient_charge_mirror', 'dept_code', 'varchar(32)', '??????????', NULL);
/
CALL add_table_column('his_inpatient_charge_mirror', 'dept_name', 'varchar(128)', '?????????', NULL);
/
CALL add_table_column('his_inpatient_charge_mirror', 'doctor_id', 'varchar(32)', '??????ID', NULL);
/
CALL add_table_column('his_inpatient_charge_mirror', 'doctor_name', 'varchar(128)', '?????????', NULL);
/
CALL add_table_column('his_inpatient_charge_mirror', 'charge_item_id', 'varchar(64)', '????????ID', NULL);
/
CALL add_table_column('his_inpatient_charge_mirror', 'item_name', 'varchar(512)', '??????', NULL);
/
CALL add_table_column('his_inpatient_charge_mirror', 'spec_model', 'varchar(128)', '???????', NULL);
/
CALL add_table_column('his_inpatient_charge_mirror', 'batch_no', 'varchar(128)', '????', NULL);
/
CALL add_table_column('his_inpatient_charge_mirror', 'expire_date', 'varchar(64)', '??????', NULL);
/
CALL add_table_column('his_inpatient_charge_mirror', 'use_date', 'datetime', '??????????', NULL);
/
CALL add_table_column('his_inpatient_charge_mirror', 'charge_date', 'datetime', '????????', NULL);
/
CALL add_table_column('his_inpatient_charge_mirror', 'quantity', 'decimal(18,6)', '??????', NULL);
/
CALL add_table_column('his_inpatient_charge_mirror', 'unit_price', 'decimal(18,6)', '???', NULL);
/
CALL add_table_column('his_inpatient_charge_mirror', 'total_amount', 'decimal(18,6)', '????', NULL);
/
CALL add_table_column('his_inpatient_charge_mirror', 'charge_operator', 'varchar(128)', '??????????', NULL);
/
CALL add_table_column('his_inpatient_charge_mirror', 'remark', 'varchar(512)', '???', NULL);
/
CALL add_table_column('his_inpatient_charge_mirror', 'row_fingerprint', 'varchar(64)', '?????????????', NULL);
/
CALL add_table_column('his_inpatient_charge_mirror', 'process_status', 'varchar(32) NOT NULL', 'PENDING_CONSUME/PARTIALLY_CONSUMED/CONSUMED', 'PENDING_CONSUME');
/
CALL add_table_column('his_inpatient_charge_mirror', 'create_by', 'varchar(64)', '???????', '');
/
CALL add_table_column('his_inpatient_charge_mirror', 'create_time', 'datetime', '?????????????????', NULL);
/
CALL add_table_column('his_inpatient_charge_mirror', 'update_by', 'varchar(64)', '?????????', '');
/
CALL add_table_column('his_inpatient_charge_mirror', 'update_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('his_inpatient_charge_mirror', 'process_type', 'varchar(32)', '???????? LOW_VALUE/HIGH_VALUE', NULL);
/
CALL add_table_column('his_inpatient_charge_mirror', 'process_time', 'datetime', '??????????', NULL);
/
CALL add_table_column('his_inpatient_charge_mirror', 'process_by', 'varchar(64)', '?????', NULL);
/
CALL add_table_column('his_inpatient_charge_mirror', 'process_situation', 'varchar(512)', '??????????(??????/????????)', NULL);
/
CALL add_table_column('his_inpatient_charge_mirror', 'process_party', 'varchar(32)', '???????(??????????/??????????)', NULL);
/
CALL add_table_column('his_inpatient_charge_mirror', 'exec_dept_id', 'varchar(12)', '????????ID(HIS)', NULL);
/
CALL add_table_column('his_inpatient_charge_mirror', 'exec_dept_name', 'varchar(32)', '??????????(HIS)', NULL);
/

CALL add_table_column('his_outpatient_charge_mirror', 'id', 'varchar(36) NOT NULL', '????UUID', NULL);
/
CALL add_table_column('his_outpatient_charge_mirror', 'tenant_id', 'varchar(36) NOT NULL', '?????ID', NULL);
/
CALL add_table_column('his_outpatient_charge_mirror', 'fetch_batch_id', 'varchar(36)', '?????????ID', NULL);
/
CALL add_table_column('his_outpatient_charge_mirror', 'his_outpatient_charge_id', 'varchar(32) NOT NULL', 'HIS????????????????', NULL);
/
CALL add_table_column('his_outpatient_charge_mirror', 'his_outpatient_charge_id_tf', 'varchar(32)', '??????????????????????ID', NULL);
/
CALL add_table_column('his_outpatient_charge_mirror', 'patient_id', 'varchar(32)', '??????ID', NULL);
/
CALL add_table_column('his_outpatient_charge_mirror', 'patient_name', 'varchar(128)', '?????????', NULL);
/
CALL add_table_column('his_outpatient_charge_mirror', 'patient_sex', 'varchar(16)', '????????????', NULL);
/
CALL add_table_column('his_outpatient_charge_mirror', 'outpatient_no', 'varchar(64)', '??????', NULL);
/
CALL add_table_column('his_outpatient_charge_mirror', 'clinic_code', 'varchar(32)', '??????', NULL);
/
CALL add_table_column('his_outpatient_charge_mirror', 'clinic_name', 'varchar(128)', '?????', NULL);
/
CALL add_table_column('his_outpatient_charge_mirror', 'doctor_id', 'varchar(32)', '??????ID', NULL);
/
CALL add_table_column('his_outpatient_charge_mirror', 'doctor_name', 'varchar(128)', '?????????', NULL);
/
CALL add_table_column('his_outpatient_charge_mirror', 'charge_item_id', 'varchar(64)', '????????ID', NULL);
/
CALL add_table_column('his_outpatient_charge_mirror', 'item_name', 'varchar(512)', '??????', NULL);
/
CALL add_table_column('his_outpatient_charge_mirror', 'spec_model', 'varchar(128)', '???????', NULL);
/
CALL add_table_column('his_outpatient_charge_mirror', 'batch_no', 'varchar(128)', '????', NULL);
/
CALL add_table_column('his_outpatient_charge_mirror', 'expire_date', 'varchar(64)', '??????', NULL);
/
CALL add_table_column('his_outpatient_charge_mirror', 'charge_date', 'varchar(32)', '????????', NULL);
/
CALL add_table_column('his_outpatient_charge_mirror', 'quantity', 'decimal(18,6)', '??????', NULL);
/
CALL add_table_column('his_outpatient_charge_mirror', 'unit_price', 'decimal(18,6)', '???', NULL);
/
CALL add_table_column('his_outpatient_charge_mirror', 'total_amount', 'decimal(18,6)', '????', NULL);
/
CALL add_table_column('his_outpatient_charge_mirror', 'charge_operator', 'varchar(128)', '??????????', NULL);
/
CALL add_table_column('his_outpatient_charge_mirror', 'payment_type', 'varchar(32)', '?????????', NULL);
/
CALL add_table_column('his_outpatient_charge_mirror', 'receipt_no', 'varchar(64)', '?????', NULL);
/
CALL add_table_column('his_outpatient_charge_mirror', 'remark', 'varchar(512)', '???', NULL);
/
CALL add_table_column('his_outpatient_charge_mirror', 'row_fingerprint', 'varchar(64)', '?????????????', NULL);
/
CALL add_table_column('his_outpatient_charge_mirror', 'process_status', 'varchar(32) NOT NULL', 'PENDING_CONSUME/PARTIALLY_CONSUMED/CONSUMED', 'PENDING_CONSUME');
/
CALL add_table_column('his_outpatient_charge_mirror', 'create_by', 'varchar(64)', '???????', '');
/
CALL add_table_column('his_outpatient_charge_mirror', 'create_time', 'datetime', '?????????????????', NULL);
/
CALL add_table_column('his_outpatient_charge_mirror', 'update_by', 'varchar(64)', '?????????', '');
/
CALL add_table_column('his_outpatient_charge_mirror', 'update_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('his_outpatient_charge_mirror', 'process_type', 'varchar(32)', '???????? LOW_VALUE/HIGH_VALUE', NULL);
/
CALL add_table_column('his_outpatient_charge_mirror', 'process_time', 'datetime', '??????????', NULL);
/
CALL add_table_column('his_outpatient_charge_mirror', 'process_by', 'varchar(64)', '?????', NULL);
/
CALL add_table_column('his_outpatient_charge_mirror', 'process_situation', 'varchar(512)', '??????????(??????/????????)', NULL);
/
CALL add_table_column('his_outpatient_charge_mirror', 'process_party', 'varchar(32)', '???????(??????????/??????????)', NULL);
/
CALL add_table_column('his_outpatient_charge_mirror', 'exec_dept_id', 'varchar(12)', '????????ID(HIS)', NULL);
/
CALL add_table_column('his_outpatient_charge_mirror', 'exec_dept_name', 'varchar(32)', '??????????(HIS)', NULL);
/

CALL add_table_column('his_charge_fetch_batch', 'id', 'varchar(36) NOT NULL', '????UUID', NULL);
/
CALL add_table_column('his_charge_fetch_batch', 'tenant_id', 'varchar(36) NOT NULL', '?????ID', NULL);
/
CALL add_table_column('his_charge_fetch_batch', 'charge_kind', 'varchar(16) NOT NULL', 'INPATIENT/OUTPATIENT', NULL);
/
CALL add_table_column('his_charge_fetch_batch', 'window_start', 'datetime NOT NULL', '????????(?)', NULL);
/
CALL add_table_column('his_charge_fetch_batch', 'window_end', 'datetime NOT NULL', '????????(??)', NULL);
/
CALL add_table_column('his_charge_fetch_batch', 'inserted_count', 'int NOT NULL', '?????????????', '0');
/
CALL add_table_column('his_charge_fetch_batch', 'skipped_count', 'int NOT NULL', '???????', '0');
/
CALL add_table_column('his_charge_fetch_batch', 'drift_count', 'int NOT NULL', '??????????????', '0');
/
CALL add_table_column('his_charge_fetch_batch', 'remark', 'varchar(500)', '???', NULL);
/
CALL add_table_column('his_charge_fetch_batch', 'create_by', 'varchar(64)', '???????', '');
/
CALL add_table_column('his_charge_fetch_batch', 'create_time', 'datetime', '????????????????', NULL);
/

CALL add_table_column('his_mirror_consume_link', 'id', 'varchar(36) NOT NULL', '????UUID', NULL);
/
CALL add_table_column('his_mirror_consume_link', 'tenant_id', 'varchar(36) NOT NULL', '?????ID', NULL);
/
CALL add_table_column('his_mirror_consume_link', 'visit_kind', 'varchar(16) NOT NULL', 'INPATIENT/OUTPATIENT', NULL);
/
CALL add_table_column('his_mirror_consume_link', 'mirror_row_id', 'varchar(36) NOT NULL', '???????????', NULL);
/
CALL add_table_column('his_mirror_consume_link', 'fetch_batch_id', 'varchar(36)', '?????????ID', NULL);
/
CALL add_table_column('his_mirror_consume_link', 'dept_batch_consume_id', 'bigint NOT NULL', '????????????????ID', NULL);
/
CALL add_table_column('his_mirror_consume_link', 'dept_batch_consume_entry_id', 'bigint NOT NULL', '???????????????????ID', NULL);
/
CALL add_table_column('his_mirror_consume_link', 'alloc_qty', 'decimal(18,6) NOT NULL', '?????????????????', '0');
/
CALL add_table_column('his_mirror_consume_link', 'create_time', 'datetime', '??????????', NULL);
/
CALL add_table_column('his_mirror_consume_link', 'dep_inventory_id', 'bigint', '???????????? stk_dep_inventory.id', NULL);
/
CALL add_table_column('his_mirror_consume_link', 'gz_dep_inventory_id', 'bigint', '???????????? gz_dep_inventory.id', NULL);
/
CALL add_table_column('his_mirror_consume_link', 'stk_dep_end_date', 'date', '?????????????????????????(????????????)', NULL);
/
CALL add_table_column('his_mirror_consume_link', 'in_hospital_code', 'varchar(200)', '????????????????', NULL);
/
CALL add_table_column('his_mirror_consume_link', 'returned_qty', 'decimal(18,6) NOT NULL', '???????????????????', '0');
/
CALL add_table_column('his_mirror_consume_link', 'refundable_remaining_qty', 'decimal(18,6)', '?????????????', NULL);
/
CALL add_table_column('his_mirror_consume_link', 'update_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('his_mirror_consume_link', 'update_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('his_mirror_consume_link', 'del_flag', 'tinyint NOT NULL', '?????????? 0?? 1??????', '0');
/
CALL add_table_column('his_mirror_consume_link', 'delete_by', 'varchar(64)', '?????????', NULL);
/
CALL add_table_column('his_mirror_consume_link', 'delete_time', 'datetime', '????????????', NULL);
/
CALL add_table_column('his_mirror_consume_link', 'confirm_status', 'tinyint NOT NULL', '???????????? 0????? 1???', '0');
/
CALL add_table_column('his_mirror_consume_link', 'confirm_id', 'varchar(36)', 'gz_high_consume_confirm.id', NULL);
/
CALL add_table_column('his_mirror_consume_link', 'traceability_id', 'bigint', '????????? gz_traceability.id', NULL);
/
CALL add_table_column('his_mirror_consume_link', 'traceability_entry_id', 'bigint', '???????????? gz_traceability_entry.id', NULL);
/
-- ????? traceability ??????????? dept_batch_consume_*??????? NULL???? table.sql ?????????????????????????????? NOT NULL??
ALTER TABLE `his_mirror_consume_link`
  MODIFY COLUMN `dept_batch_consume_id` bigint DEFAULT NULL COMMENT '???????????????? t_hc_ks_xh.id???????/???????????',
  MODIFY COLUMN `dept_batch_consume_entry_id` bigint DEFAULT NULL COMMENT '??????????????????? t_hc_ks_xh_entry.id???????/???????????';
/
CALL add_table_column('gz_traceability', 'visit_kind', 'varchar(16)', 'INPATIENT/OUTPATIENT??HIS???????????????', NULL);
/
CALL add_table_column('gz_traceability', 'mirror_row_id', 'varchar(36)', 'HIS??????????ID', NULL);
/
CALL add_table_column('gz_traceability', 'trace_source', 'varchar(32)', 'HIS_MIRROR_HIGH=HIS?????????????', NULL);
/
CALL add_table_column('gz_high_consume_confirm_line', 'traceability_entry_id', 'bigint', '???????????? gz_traceability_entry.id', NULL);
/

-- HIS ????????????????????????????????????????????????????
CALL add_table_column('gz_traceability', 'write_off_dept_id', 'bigint', '???????ID??HIS???????????????????????????????', NULL);
/
CALL add_table_column('his_mirror_consume_link', 'write_off_dept_id', 'bigint', '???????ID??????????????????????????????', NULL);
/
UPDATE his_mirror_consume_link l
INNER JOIN gz_traceability t ON t.id = l.traceability_id
    AND t.tenant_id = l.tenant_id
    AND ifnull(t.del_flag, 0) = 0
    AND t.trace_source = 'HIS_MIRROR_HIGH'
SET l.write_off_dept_id = t.exec_dept_id
WHERE l.write_off_dept_id IS NULL
  AND l.traceability_id IS NOT NULL
  AND t.exec_dept_id IS NOT NULL;
/
UPDATE gz_traceability t
SET t.write_off_dept_id = t.exec_dept_id
WHERE t.trace_source = 'HIS_MIRROR_HIGH'
  AND t.write_off_dept_id IS NULL
  AND t.exec_dept_id IS NOT NULL;
/

CREATE TABLE IF NOT EXISTS `gz_high_consume_confirm` (
  `id` varchar(36) NOT NULL COMMENT '????UUID7',
  `tenant_id` varchar(36) NOT NULL COMMENT '?????ID',
  `confirm_no` varchar(32) NOT NULL COMMENT '???????',
  `department_id` bigint NOT NULL COMMENT '???ID',
  `warehouse_id` bigint NOT NULL COMMENT '?????????ID',
  `confirm_time` datetime NOT NULL COMMENT '????????',
  `confirm_by` varchar(64) DEFAULT NULL COMMENT '???',
  `period_begin` datetime DEFAULT NULL COMMENT '?????????????????',
  `period_end` datetime DEFAULT NULL COMMENT '?????????????????',
  `remark` varchar(500) DEFAULT NULL COMMENT '???',
  `del_flag` tinyint NOT NULL DEFAULT 0 COMMENT '??????????',
  `create_by` varchar(64) DEFAULT NULL COMMENT '???????',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '??????????',
  `update_by` varchar(64) DEFAULT NULL COMMENT '?????????',
  `update_time` datetime DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '????????????',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_gz_hcc_confirm_no` (`tenant_id`,`confirm_no`),
  KEY `idx_gz_hcc_dept` (`tenant_id`,`department_id`,`confirm_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='????????????????';
/

CREATE TABLE IF NOT EXISTS `gz_high_consume_confirm_line` (
  `id` varchar(36) NOT NULL COMMENT '????UUID7',
  `tenant_id` varchar(36) NOT NULL COMMENT '?????ID',
  `confirm_id` varchar(36) NOT NULL COMMENT 'gz_high_consume_confirm.id',
  `consume_link_id` varchar(36) NOT NULL COMMENT 'his_mirror_consume_link.id',
  `dept_batch_consume_entry_id` bigint DEFAULT NULL COMMENT '??????????ID????????',
  `traceability_entry_id` bigint DEFAULT NULL COMMENT '???????????? gz_traceability_entry.id',
  `del_flag` tinyint NOT NULL DEFAULT 0 COMMENT '??????????',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '??????????',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_gz_hccl_link` (`consume_link_id`),
  KEY `idx_gz_hccl_confirm` (`tenant_id`,`confirm_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='???????????????????';
/

CREATE TABLE IF NOT EXISTS `gz_high_consume_confirm_bill` (
  `id` varchar(36) NOT NULL COMMENT '????UUID7',
  `tenant_id` varchar(36) NOT NULL COMMENT '?????ID',
  `confirm_id` varchar(36) NOT NULL COMMENT 'gz_high_consume_confirm.id',
  `supplier_id` varchar(128) DEFAULT NULL COMMENT '???????ID',
  `bill_type` int NOT NULL COMMENT '101????? 201?????',
  `stk_io_bill_id` bigint NOT NULL COMMENT 'stk_io_bill.id',
  `bill_no` varchar(64) NOT NULL COMMENT '???',
  `del_flag` tinyint NOT NULL DEFAULT 0 COMMENT '??????????',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '??????????',
  PRIMARY KEY (`id`),
  KEY `idx_gz_hccb_confirm` (`tenant_id`,`confirm_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='????????????????????????????';
/

CREATE TABLE IF NOT EXISTS `sb_tenant_setting` (
  `id` varchar(36) NOT NULL COMMENT '????UUID7',
  `tenant_id` varchar(36) NOT NULL COMMENT '?????ID(sb_customer.customer_id)',
  `setting_key` varchar(128) NOT NULL COMMENT '???????',
  `setting_value` varchar(500) DEFAULT NULL COMMENT '???????',
  `remark` varchar(500) DEFAULT NULL COMMENT '????',
  `del_flag` tinyint NOT NULL DEFAULT 0 COMMENT '??????????',
  `create_by` varchar(64) DEFAULT NULL COMMENT '???????',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '??????????',
  `update_by` varchar(64) DEFAULT NULL COMMENT '?????????',
  `update_time` datetime DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '????????????',
  `delete_by` varchar(64) DEFAULT NULL COMMENT '?????????',
  `delete_time` datetime DEFAULT NULL COMMENT '????????????',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_sb_tenant_setting` (`tenant_id`,`setting_key`),
  KEY `idx_sb_tenant_setting_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='????????????????';
/

CREATE TABLE IF NOT EXISTS `his_billing_refund_order` (
  `id` varchar(36) NOT NULL COMMENT '????UUID7',
  `tenant_id` varchar(36) NOT NULL COMMENT '?????ID',
  `visit_kind` varchar(16) NOT NULL COMMENT 'INPATIENT/OUTPATIENT',
  `refund_mirror_row_id` varchar(36) DEFAULT NULL COMMENT '?????????????ID',
  `origin_charge_detail_id` varchar(64) NOT NULL COMMENT '????????????ID(HIS)',
  `origin_mirror_row_id` varchar(36) DEFAULT NULL COMMENT '?????????????ID',
  `refund_qty` decimal(18,6) NOT NULL COMMENT '??????????????',
  `value_level` char(1) NOT NULL DEFAULT '2' COMMENT '1????? 2?????',
  `process_status` varchar(24) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/DONE/FAILED',
  `fail_reason` varchar(500) DEFAULT NULL COMMENT '????????',
  `patient_name` varchar(128) DEFAULT NULL COMMENT '?????????????',
  `department_id` bigint DEFAULT NULL COMMENT '???ID????',
  `department_name` varchar(200) DEFAULT NULL COMMENT '?????????',
  `remark` varchar(500) DEFAULT NULL COMMENT '???',
  `del_flag` tinyint NOT NULL DEFAULT 0 COMMENT '??????????',
  `create_by` varchar(64) DEFAULT NULL COMMENT '???????',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '??????????',
  `update_by` varchar(64) DEFAULT NULL COMMENT '?????????',
  `update_time` datetime DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '????????????',
  `delete_by` varchar(64) DEFAULT NULL COMMENT '?????????',
  `delete_time` datetime DEFAULT NULL COMMENT '????????????',
  PRIMARY KEY (`id`),
  KEY `idx_hbro_tenant_origin` (`tenant_id`,`origin_charge_detail_id`),
  KEY `idx_hbro_mirror` (`tenant_id`,`origin_mirror_row_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='?????????????';
/

CREATE TABLE IF NOT EXISTS `his_billing_refund_order_line` (
  `id` varchar(36) NOT NULL COMMENT '????UUID7',
  `tenant_id` varchar(36) NOT NULL COMMENT '?????ID',
  `refund_order_id` varchar(36) NOT NULL COMMENT '??? his_billing_refund_order.id',
  `consume_link_id` varchar(36) DEFAULT NULL COMMENT 'his_mirror_consume_link.id',
  `return_qty` decimal(18,6) NOT NULL COMMENT '???????????????',
  `dep_inventory_id` bigint DEFAULT NULL COMMENT '?????????????? stk_dep_inventory.id',
  `gz_dep_inventory_id` bigint DEFAULT NULL COMMENT '?????????????? gz_dep_inventory.id',
  `in_hospital_code` varchar(200) DEFAULT NULL COMMENT '????????????',
  `batch_no` varchar(100) DEFAULT NULL COMMENT '?????????',
  `end_date_snapshot` date DEFAULT NULL COMMENT '?????????????',
  `remark` varchar(500) DEFAULT NULL COMMENT '???',
  `del_flag` tinyint NOT NULL DEFAULT 0 COMMENT '??????????',
  `create_by` varchar(64) DEFAULT NULL COMMENT '???????',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '??????????',
  `update_by` varchar(64) DEFAULT NULL COMMENT '?????????',
  `update_time` datetime DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '????????????',
  `delete_by` varchar(64) DEFAULT NULL COMMENT '?????????',
  `delete_time` datetime DEFAULT NULL COMMENT '????????????',
  PRIMARY KEY (`id`),
  KEY `idx_hbrol_refund` (`tenant_id`,`refund_order_id`),
  KEY `idx_hbrol_link` (`consume_link_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='???????????????';
/

UPDATE his_mirror_consume_link
SET refundable_remaining_qty = IFNULL(alloc_qty, 0)
WHERE IFNULL(del_flag, 0) = 0
  AND refundable_remaining_qty IS NULL
  AND IFNULL(returned_qty, 0) = 0;
/

-- ========== ???????????????????????????????? SQL??==========
-- ????????? SQL ?????????????????????????????????????????????????????????????

-- 1) ????????????????????????????????????del_flag/delete_by/delete_time??
SELECT c.table_name,
       MAX(CASE WHEN c.column_name = 'del_flag' THEN 1 ELSE 0 END) AS has_del_flag,
       MAX(CASE WHEN c.column_name = 'delete_by' THEN 1 ELSE 0 END) AS has_delete_by,
       MAX(CASE WHEN c.column_name = 'delete_time' THEN 1 ELSE 0 END) AS has_delete_time
FROM information_schema.columns c
WHERE c.table_schema = DATABASE()
  AND c.table_name IN (
    'gz_order','gz_order_entry','gz_shipment','gz_shipment_entry',
    'gz_refund_goods','gz_refund_goods_entry','gz_traceability','gz_traceability_entry',
    'gz_depot_inventory','gz_dep_inventory','gz_dep_apply','gz_dep_apply_entry','gz_patient_info'
  )
GROUP BY c.table_name
ORDER BY c.table_name;
/

-- 2) ?????????????/??????????????????
SELECT c.table_name,
       MAX(CASE WHEN c.column_name = 'master_barcode' THEN 1 ELSE 0 END) AS has_master_barcode,
       MAX(CASE WHEN c.column_name = 'secondary_barcode' THEN 1 ELSE 0 END) AS has_secondary_barcode,
       MAX(CASE WHEN c.column_name = 'supplier_id' THEN 1 ELSE 0 END) AS has_supplier_id
FROM information_schema.columns c
WHERE c.table_schema = DATABASE()
  AND c.table_name IN (
    'gz_order_entry','gz_shipment_entry','gz_refund_goods_entry',
    'gz_traceability_entry','gz_dep_apply_entry','gz_depot_inventory','gz_dep_inventory'
  )
GROUP BY c.table_name
ORDER BY c.table_name;
/

-- 3) gz_order ??????????department_id/is_follow_flag???????
SELECT c.table_name,
       MAX(CASE WHEN c.column_name = 'department_id' THEN 1 ELSE 0 END) AS has_department_id,
       MAX(CASE WHEN c.column_name = 'is_follow_flag' THEN 1 ELSE 0 END) AS has_is_follow_flag
FROM information_schema.columns c
WHERE c.table_schema = DATABASE()
  AND c.table_name = 'gz_order'
GROUP BY c.table_name;
/

-- 4) ?????????????/?????????????????????????????????? perms??
SELECT m.menu_id, m.menu_name, m.parent_id, m.perms, m.menu_type, m.status
FROM sys_menu m
WHERE m.perms IN (
  'gz:traceability:list','gz:traceability:query','gz:traceability:add',
  'gz:traceability:edit','gz:traceability:remove','gz:traceability:audit',
  'gz:traceability:export','gz:traceability:printMaterial','gz:traceability:printBarcode'
)
ORDER BY m.menu_type, m.menu_id;
/

CALL add_table_column('stk_io_bill_entry', 'delivery_line_sign', 'varchar(512)', '??????????????????????????LIST???????????????', null);
/
CALL add_table_column('stk_io_bill_entry', 'delivery_line_qty_cap', 'decimal(18,4)', '???????????????????????????????????????', null);
/

CREATE TABLE IF NOT EXISTS `stk_delivery_line_cap` (
  `id` varchar(36) NOT NULL COMMENT '????UUID7',
  `tenant_id` varchar(36) NOT NULL COMMENT '?????ID',
  `delivery_no` varchar(64) NOT NULL COMMENT '?????????',
  `line_sign` varchar(512) NOT NULL COMMENT '???????????????????',
  `qty_cap` decimal(18,4) NOT NULL COMMENT '??????????????????????????????????????????????????????',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '??????????',
  `update_time` datetime DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '????????????',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_stk_delivery_line_cap` (`tenant_id`, `delivery_no`, `line_sign`(191)),
  KEY `idx_stk_delivery_line_cap_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='????????????????????????????????????????????????????????????????';
/

CREATE TABLE IF NOT EXISTS `spd_foundation_data_snapshot` (
  `id` varchar(36) NOT NULL COMMENT '????UUID7??36???',
  `tenant_id` varchar(36) NOT NULL COMMENT '?????ID',
  `entity_type` varchar(32) NOT NULL COMMENT '??????????SUPPLIER/FACTORY/DEPARTMENT/WAREHOUSE_CATEGORY/FINANCE_CATEGORY',
  `entity_id` varchar(64) NOT NULL COMMENT '?????????????????',
  `before_json` mediumtext COMMENT '????????JSON????',
  `after_json` mediumtext COMMENT '???????JSON????',
  `create_by` varchar(64) DEFAULT NULL COMMENT '??????',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '??????????',
  PRIMARY KEY (`id`),
  KEY `idx_spd_fd_snap_tenant_entity` (`tenant_id`, `entity_type`, `entity_id`),
  KEY `idx_spd_fd_snap_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='??????????????????????????????????/????/???/?????????/??????????';
/

-- 5) ?????? create_by/update_by/delete_by ?????????????????????????ID??????????????????????
-- ????????????????? user_id??????????????????????? user_name?????????????????????????
SELECT 'gz_order' AS table_name, COUNT(*) AS suspect_rows
FROM gz_order
WHERE del_flag != 1
  AND (
    (create_by IS NOT NULL AND create_by <> '' AND create_by NOT REGEXP '^[0-9]+$')
    OR (update_by IS NOT NULL AND update_by <> '' AND update_by NOT REGEXP '^[0-9]+$')
    OR (delete_by IS NOT NULL AND delete_by <> '' AND delete_by NOT REGEXP '^[0-9]+$')
  );
/

-- ========== ?????????????/???????????????????????????????????/?????????????????????? material/table.sql ???? ==========
CALL add_table_column('stk_io_bill_entry', 'fixed_package_barcode', 'varchar(200)', '??????????????????????/?????/????????', null);
/
CALL add_table_column('stk_inventory', 'lv_inhospital_package_code', 'varchar(200)', '?????????????????????????????????????', null);
/
CALL add_table_column('stk_dep_inventory', 'lv_inhospital_package_code', 'varchar(200)', '?????????????????????????????????????', null);
/
CALL add_table_column('fd_warehouse', 'lv_audit_gen_inhospital_in', 'tinyint', '????????????????????????????????????? 0?1???', '0');
/
CALL add_table_column('fd_warehouse', 'lv_audit_gen_inhospital_out', 'tinyint', '????????????????????????????????????? 0?1???', '0');
/
CALL add_table_column('gz_depot_inventory', 'material_name', 'varchar(256)', '??????????????????????', null);
/
CALL add_table_column('gz_depot_inventory', 'material_speci', 'varchar(256)', '???????', null);
/
CALL add_table_column('gz_depot_inventory', 'material_model', 'varchar(256)', '????????', null);
/
CALL add_table_column('gz_depot_inventory', 'factory_name', 'varchar(256)', '??????????????', null);
/
CALL add_table_column('gz_depot_inventory', 'supplier_name', 'varchar(256)', '?????????????', null);
/
CALL add_table_column('gz_depot_inventory', 'finance_category_name', 'varchar(200)', '??????????????', null);
/
CALL add_table_column('gz_dep_inventory', 'material_name', 'varchar(256)', '??????????????????????', null);
/
CALL add_table_column('gz_dep_inventory', 'material_speci', 'varchar(256)', '???????', null);
/
CALL add_table_column('gz_dep_inventory', 'material_model', 'varchar(256)', '????????', null);
/
CALL add_table_column('gz_dep_inventory', 'factory_name', 'varchar(256)', '??????????????', null);
/
CALL add_table_column('gz_dep_inventory', 'supplier_name', 'varchar(256)', '?????????????', null);
/
CALL add_table_column('gz_order_entry_inhospitalcode_list', 'material_name', 'varchar(256)', '????????????????????????????', null);
/
CALL add_table_column('gz_order_entry_inhospitalcode_list', 'material_speci', 'varchar(256)', '???????', null);
/
CALL add_table_column('gz_order_entry_inhospitalcode_list', 'material_model', 'varchar(256)', '????????', null);
/
CALL add_table_column('gz_order_entry_inhospitalcode_list', 'material_unit_name', 'varchar(64)', '?????????', null);
/
CALL add_table_column('gz_order_entry_inhospitalcode_list', 'factory_id', 'bigint', '????????ID????', null);
/
CALL add_table_column('gz_order_entry_inhospitalcode_list', 'factory_name', 'varchar(256)', '??????????????', null);
/
CALL add_table_column('gz_order_entry_inhospitalcode_list', 'supplier_name', 'varchar(256)', '?????????????', null);
/
CALL add_table_column('gz_order_entry_inhospitalcode_list', 'warehouse_name', 'varchar(200)', '??????????', null);
/
CALL add_table_column('gz_order_entry_inhospitalcode_list', 'finance_category_name', 'varchar(200)', '??????????????', null);
/
CALL add_table_column('gz_order_entry_inhospitalcode_list', 'register_no', 'varchar(128)', '??????????', null);
/
CALL add_table_column('gz_order_entry_inhospitalcode_list', 'brand_name', 'varchar(128)', '??????????', null);
/
CALL add_table_column('gz_order_entry_inhospitalcode_list', 'hc_barcode_master_id', 'varchar(36)', '?????? hc_barcode_master.id', null);
/

-- ========== ??????????/???????????????????????????????????????? ==========
CALL add_table_column('stk_io_stocktaking', 'uuid_id', 'varchar(36)', '?????????UUID7', null);
/
CALL add_table_column('stk_io_stocktaking', 'audit_adjusts_inventory', 'tinyint NOT NULL', '0????????????? 1????????', '0');
/
CALL add_table_column('stk_io_stocktaking', 'reject_reason', 'varchar(500)', '??????????', null);
/
CALL add_table_column('stk_io_stocktaking', 'delete_by', 'varchar(64)', '?????????', null);
/
CALL add_table_column('stk_io_stocktaking', 'delete_time', 'datetime', '????????????', null);
/
CALL add_table_column('stk_io_stocktaking_entry', 'entry_uuid', 'varchar(36)', '?????UUID7', null);
/
CALL add_table_column('stk_io_stocktaking_entry', 'orig_batch_id', 'bigint', '??????stk_batch.id????', null);
/
CALL add_table_column('stk_io_stocktaking_entry', 'orig_batch_no_snapshot', 'varchar(100)', '???????????', null);
/
CALL add_table_column('stk_io_stocktaking_entry', 'kc_no_str', 'varchar(64)', '?????????????ID(????)', null);
/
CALL add_table_column('stk_io_stocktaking_entry', 'warehouse_id_str', 'varchar(64)', '????ID?????????', null);
/
CALL add_table_column('stk_io_stocktaking_entry', 'department_id_str', 'varchar(64)', '???ID?????????', null);
/
CALL add_table_column('stk_io_stocktaking_entry', 'supplier_id_str', 'varchar(64)', '???????ID?????????', null);
/
CALL add_table_column('stk_io_stocktaking_entry', 'stock_no', 'varchar(64)', '?????????(??????????????????????????)', NULL);
/
CALL add_table_column('stk_io_stocktaking_entry', 'counted_flag', 'tinyint NOT NULL DEFAULT 0', '???????? 0? 1???', NULL);
/
CALL add_table_column('stk_io_stocktaking_entry', 'his_id', 'varchar(128)', '??????/HIS????????????ID', NULL);
/
CALL add_table_column('stk_io_stocktaking_entry', 'third_party_batch_no', 'varchar(128)', '??????????????', NULL);
/
CALL add_table_column('stk_inventory', 'third_party_batch_no', 'varchar(128)', '??????????????', NULL);
/
CALL add_table_column('stk_io_profit_loss', 'uuid_id', 'varchar(36)', '?????????UUID7', null);
/
CALL add_table_column('stk_io_profit_loss', 'stocktaking_uuid', 'varchar(36)', '?????????????uuid', null);
/
CALL add_table_column('stk_io_profit_loss', 'delete_by', 'varchar(64)', '?????????', null);
/
CALL add_table_column('stk_io_profit_loss', 'delete_time', 'datetime', '????????????', null);
/
CALL add_table_column('stk_io_profit_loss', 'biz_scope', 'varchar(16) NOT NULL', 'WH???????? DEP???????', 'WH');
/
CALL add_table_column('stk_io_profit_loss', 'department_id', 'bigint', '???ID', null);
/
CALL add_table_column('stk_io_profit_loss', 'department_name_snap', 'varchar(200)', '?????????', null);
/
CALL add_table_column('stk_io_profit_loss_entry', 'dep_inventory_id', 'bigint', '????????????id??????????', null);
/
CALL add_table_column('stk_io_profit_loss_entry', 'department_name_snap', 'varchar(200)', '?????????', null);
/
CALL add_table_column('stk_io_profit_loss_entry', 'return_warehouse_id', 'bigint', '????????????????????', null);
/
CALL add_table_column('stk_io_profit_loss_entry', 'result_dep_inventory_id', 'bigint', '???????????????????id', null);
/
CALL add_table_column('stk_io_profit_loss_entry', 'entry_uuid', 'varchar(36)', '?????UUID7', null);
/
CALL add_table_column('stk_io_profit_loss_entry', 'stocktaking_line_uuid', 'varchar(36)', '?????????????entry_uuid', null);
/
CALL add_table_column('stk_io_profit_loss_entry', 'orig_batch_no', 'varchar(100)', '??????????????', null);
/
CALL add_table_column('stk_io_profit_loss_entry', 'orig_batch_id', 'bigint', '???????stk_batch.id', null);
/
CALL add_table_column('stk_io_profit_loss_entry', 'pl_kind', 'varchar(16)', 'SURPLUS/LOSS', null);
/
CALL add_table_column('stk_io_profit_loss_entry', 'material_name_snap', 'varchar(256)', '??????????', null);
/
CALL add_table_column('stk_io_profit_loss_entry', 'material_speci_snap', 'varchar(256)', '???????', null);
/
CALL add_table_column('stk_io_profit_loss_entry', 'warehouse_name_snap', 'varchar(200)', '??????????', null);
/
CALL add_table_column('stk_io_profit_loss_entry', 'surplus_stk_batch_id', 'bigint', '????????????stk_batch.id', null);
/
CALL add_table_column('stk_io_profit_loss_entry', 'result_stk_inventory_id', 'bigint', '????????????stk_inventory.id', null);
/

-- ========== ?????????????/??/??????????????????????????????? varchar ???? ==========
CALL add_table_column('stk_io_bill_entry', 'warehouse_id_str', 'varchar(64)', '????ID????(varchar)', null);
/
CALL add_table_column('stk_io_bill_entry', 'supplier_id_str', 'varchar(64)', '???????ID????(varchar)', null);
/
CALL add_table_column('stk_io_bill_entry', 'department_id_str', 'varchar(64)', '???ID????(varchar)', null);
/
CALL add_table_column('t_hc_ck_flow', 'warehouse_id_str', 'varchar(64)', '????ID(varchar????)', null);
/
CALL add_table_column('t_hc_ck_flow', 'supplier_id_str', 'varchar(64)', '???????ID(varchar????)', null);
/
CALL add_table_column('t_hc_ck_flow', 'department_id_str', 'varchar(64)', '???ID(varchar????)', null);
/
CALL add_table_column('t_hc_ks_flow', 'warehouse_id_str', 'varchar(64)', '????ID(varchar????)', null);
/
CALL add_table_column('t_hc_ks_flow', 'department_id_str', 'varchar(64)', '???ID(varchar????)', null);
/

-- ========== ??????? t_hc_ck_flow / t_hc_ks_flow??varchar ?????????/????????????? gz_*_flow ????????==========
CALL add_table_column('t_hc_ck_flow', 'bill_no', 'varchar(128)', '????????????', null);
/
CALL add_table_column('t_hc_ck_flow', 'bill_id_str', 'varchar(64)', '???ID varchar???? bill_id ?????????????????????????', null);
/
CALL add_table_column('t_hc_ck_flow', 'entry_id_str', 'varchar(64)', '?????ID varchar???? entry_id ???????', null);
/
CALL add_table_column('t_hc_ck_flow', 'material_id_str', 'varchar(64)', '????ID varchar???? material_id ???????', null);
/
CALL add_table_column('t_hc_ck_flow', 'kc_no_str', 'varchar(64)', '????????????? stk_inventory.id varchar', null);
/
CALL add_table_column('t_hc_ck_flow', 'batch_id_str', 'varchar(64)', '???? stk_batch.id varchar', null);
/
CALL add_table_column('t_hc_ck_flow', 'factory_id_str', 'varchar(64)', '???????? fd_factory.factory_id varchar', null);
/
CALL add_table_column('t_hc_ck_flow', 'supplier_name', 'varchar(256)', '?????????????', null);
/
CALL add_table_column('t_hc_ks_flow', 'bill_no', 'varchar(128)', '????????????', null);
/
CALL add_table_column('t_hc_ks_flow', 'bill_id_str', 'varchar(64)', '???ID varchar???? bill_id ???????', null);
/
CALL add_table_column('t_hc_ks_flow', 'entry_id_str', 'varchar(64)', '?????ID varchar???? entry_id ???????', null);
/
CALL add_table_column('t_hc_ks_flow', 'material_id_str', 'varchar(64)', '????ID varchar???? material_id ???????', null);
/
CALL add_table_column('t_hc_ks_flow', 'kc_no_str', 'varchar(64)', '???????????? stk_dep_inventory.id varchar', null);
/
CALL add_table_column('t_hc_ks_flow', 'batch_id_str', 'varchar(64)', '???? stk_batch.id varchar', null);
/
CALL add_table_column('t_hc_ks_flow', 'factory_id_str', 'varchar(64)', '???????? fd_factory.factory_id varchar', null);
/
CALL add_table_column('t_hc_ks_flow', 'supplier_name', 'varchar(256)', '?????????????', null);
/
CALL add_table_column('gz_wh_flow', 'department_name', 'varchar(200)', '????????????? gz_dep_flow ???????', null);
/

-- ========== ???????????? bigint + ???????/?????? ==========
CALL add_table_column('t_hc_ck_flow', 'department_id', 'bigint', '???ID????????????????????????', null);
/
CALL add_table_column('t_hc_ck_flow', 'material_code', 'varchar(128)', '???????????', null);
/
CALL add_table_column('t_hc_ck_flow', 'material_name', 'varchar(256)', '??????????', null);
/
CALL add_table_column('t_hc_ks_flow', 'material_code', 'varchar(128)', '???????????', null);
/
CALL add_table_column('t_hc_ks_flow', 'material_name', 'varchar(256)', '??????????', null);
/
CALL add_table_column('gz_order_entry', 'warehouse_id_str', 'varchar(64)', '????ID????(varchar)', null);
/
CALL add_table_column('gz_order_entry', 'supplier_id_str', 'varchar(64)', '???????ID????(varchar)', null);
/
CALL add_table_column('gz_order_entry', 'department_id_str', 'varchar(64)', '???ID????(varchar)', null);
/
CALL add_table_column('gz_wh_flow', 'department_id', 'varchar(64)', '???ID????', null);
/

-- ========== spd_scm_* ???????del_flag ??????????????1=???????????????? 2 ????? 1??==========
UPDATE spd_scm_tenant_bind SET del_flag = '1' WHERE del_flag = '2';
/
UPDATE spd_scm_supplier_bind SET del_flag = '1' WHERE del_flag = '2';
/
ALTER TABLE spd_scm_tenant_bind MODIFY COLUMN `del_flag` char(1) NOT NULL DEFAULT '0' COMMENT '0?? 1??????';
/
ALTER TABLE spd_scm_supplier_bind MODIFY COLUMN `del_flag` char(1) NOT NULL DEFAULT '0' COMMENT '0?? 1??????';
/

-- ========== ????????????????????????????????? ==========
CALL add_table_column('his_patient_charge_mirror_unified', 'value_level', 'varchar(8)', '???????(???????????????????,1??2??)', NULL);
/
CALL add_table_column('his_patient_charge_mirror_unified', 'process_party', 'varchar(32)', '?????????????????????????????????????', NULL);
/
CALL add_table_column('his_patient_charge_mirror_unified', 'process_situation', 'varchar(512)', '??????????????????????/????????????', NULL);
/
CALL add_table_column('his_patient_charge_mirror_unified', 'patient_sex', 'varchar(16)', '????????????', NULL);
/
CALL add_table_column('his_patient_charge_mirror_unified', 'patient_name_referred', 'varchar(128)', '??????????????????(?????)', NULL);
/
CALL add_table_column('his_patient_charge_mirror_unified', 'exec_dept_id', 'varchar(12)', '????????ID(HIS)', NULL);
/
CALL add_table_column('his_patient_charge_mirror_unified', 'exec_dept_name', 'varchar(32)', '??????????(HIS)', NULL);
/

-- ========== ???????????????????????1????? 2??????? ==========
CALL add_table_column('dep_purchase_apply', 'is_gz', 'char(1)', '?????????????1????? 2???????', NULL);
/
CALL add_table_column('dep_purchase_apply_agg_entry', 'is_gz', 'char(1)', '高低值标志（1高值 2低值，来自产品档案）', NULL);
/
CALL add_table_column('dep_purchase_apply_agg_entry', 'producer', 'varchar(255)', '生产厂家名称（选品快照）', NULL);
/
CALL add_table_column('purchase_plan', 'is_gz', 'char(1)', '?????????????1????? 2???????', NULL);
/
CALL add_table_column('purchase_order', 'is_gz', 'char(1)', '?????????????1????? 2?????????????????????', NULL);
/
CALL add_table_column('purchase_order', 'void_whole_flag', 'int NOT NULL DEFAULT 0', '???????????0? 1???', '0');
/
CALL add_table_column('purchase_order', 'void_whole_by', 'varchar(64)', '??????????', NULL);
/
CALL add_table_column('purchase_order', 'void_whole_time', 'datetime', '???????????????', NULL);
/
CALL add_table_column('purchase_order', 'void_whole_reason', 'varchar(500)', '???????????????', NULL);
/
CALL add_table_column('purchase_order', 'push_by', 'varchar(64)', '??????????????????????????????', NULL);
/

-- HIS ??????????????????/??????? fd_material.his_charge_item_id ???? + is_gz ??????1????? 2??????????????????????? 0??
-- his_charge_item_mirror.value_level / unified.value_level ????????????????????????????????
/
-- ??????????????????????????????? unified.value_level?????????? (tenant_id, charge_item_id) ??????????????????????
SET @idx_exists := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'his_patient_charge_mirror_unified' AND index_name = 'idx_hpcm_unified_tenant_item'
);
/
SET @sql_idx := IF(@idx_exists = 0,
  'CREATE INDEX idx_hpcm_unified_tenant_item ON his_patient_charge_mirror_unified (tenant_id, charge_item_id)',
  'SELECT 1');
/
PREPARE stmt_hpcm_item_idx FROM @sql_idx;
/
EXECUTE stmt_hpcm_item_idx;
/
DEALLOCATE PREPARE stmt_hpcm_item_idx;
/

-- ========== ????? HIS ?????? ??? SPD ????????????????????????????????? ==========
CALL add_table_column('fd_material', 'his_spec_packing_id', 'varchar(64)', '?????HIS?????????????????drug_spec_packing_id??', NULL);
/
CALL add_table_column('fd_unit', 'his_unit_id', 'varchar(64)', 'HIS???????ID', NULL);
/
CALL add_table_column('sys_user', 'his_identity_id', 'varchar(64)', 'HIS????????ID??????? identity_id??', NULL);
/

-- ?????????? UPSERT ????????????????????????????????? material/table.sql ??????????
SET @idx_exists := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'fd_department' AND index_name = 'uk_fd_department_tenant_his'
);
/
SET @sql_idx := IF(@idx_exists = 0,
  'ALTER TABLE fd_department ADD UNIQUE KEY uk_fd_department_tenant_his (tenant_id, his_id)',
  'SELECT 1');
/
PREPARE stmt_idx FROM @sql_idx;
/
EXECUTE stmt_idx;
/
DEALLOCATE PREPARE stmt_idx;
/
SET @idx_exists := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'fd_material' AND index_name = 'uk_fd_material_tenant_his_spec'
);
/
SET @sql_idx := IF(@idx_exists = 0,
  'ALTER TABLE fd_material ADD UNIQUE KEY uk_fd_material_tenant_his_spec (tenant_id, his_id, his_spec_packing_id)',
  'SELECT 1');
/
PREPARE stmt_idx FROM @sql_idx;
/
EXECUTE stmt_idx;
/
DEALLOCATE PREPARE stmt_idx;
/
SET @idx_exists := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'fd_warehouse_category' AND index_name = 'uk_fd_wh_cat_tenant_his'
);
/
SET @sql_idx := IF(@idx_exists = 0,
  'ALTER TABLE fd_warehouse_category ADD UNIQUE KEY uk_fd_wh_cat_tenant_his (tenant_id, his_id)',
  'SELECT 1');
/
PREPARE stmt_idx FROM @sql_idx;
/
EXECUTE stmt_idx;
/
DEALLOCATE PREPARE stmt_idx;
/
SET @idx_exists := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'fd_unit' AND index_name = 'uk_fd_unit_tenant_his'
);
/
SET @sql_idx := IF(@idx_exists = 0,
  'ALTER TABLE fd_unit ADD UNIQUE KEY uk_fd_unit_tenant_his (tenant_id, his_unit_id)',
  'SELECT 1');
/
PREPARE stmt_idx FROM @sql_idx;
/
EXECUTE stmt_idx;
/
DEALLOCATE PREPARE stmt_idx;
/
SET @idx_exists := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'sys_user' AND index_name = 'uk_sys_user_customer_his_identity'
);
/
SET @sql_idx := IF(@idx_exists = 0,
  'ALTER TABLE sys_user ADD UNIQUE KEY uk_sys_user_customer_his_identity (customer_id, his_identity_id)',
  'SELECT 1');
/
PREPARE stmt_idx FROM @sql_idx;
/
EXECUTE stmt_idx;
/
DEALLOCATE PREPARE stmt_idx;
/
SET @idx_exists := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'sys_user' AND index_name = 'uk_sys_user_customer_his'
);
/
SET @sql_idx := IF(@idx_exists = 0,
  'ALTER TABLE sys_user ADD UNIQUE KEY uk_sys_user_customer_his (customer_id, his_id)',
  'SELECT 1');
/
PREPARE stmt_idx FROM @sql_idx;
/
EXECUTE stmt_idx;
/
DEALLOCATE PREPARE stmt_idx;
/

-- ???????/???????????+HIS ????????????????????????? cleanup_duplicate_fd_supplier_factory.sql??????????? column.sql ????????????????
SET @idx_exists := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'fd_supplier' AND index_name = 'uk_fd_supplier_tenant_his'
);
/
SET @sql_idx := IF(@idx_exists = 0,
  'ALTER TABLE fd_supplier ADD UNIQUE KEY uk_fd_supplier_tenant_his (tenant_id, his_id)',
  'SELECT 1');
/
PREPARE stmt_idx FROM @sql_idx;
/
EXECUTE stmt_idx;
/
DEALLOCATE PREPARE stmt_idx;
/
SET @idx_exists := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'fd_factory' AND index_name = 'uk_fd_factory_tenant_his'
);
/
SET @sql_idx := IF(@idx_exists = 0,
  'ALTER TABLE fd_factory ADD UNIQUE KEY uk_fd_factory_tenant_his (tenant_id, his_id)',
  'SELECT 1');
/
PREPARE stmt_idx FROM @sql_idx;
/
EXECUTE stmt_idx;
/
DEALLOCATE PREPARE stmt_idx;
/

-- ========== ?? HIS ????ID?zaoqiang-tcm-001 ?? his_id? ==========
CALL add_table_column('fd_warehouse', 'his_id', 'varchar(100)', 'his???????ID???????????????????????ID???????????? storageDeptId??', NULL);
/
CALL add_table_column('stk_io_bill', 'his_in_stock_status', 'varchar(8)', '2.5.41 inStockStatus', NULL);
/
CALL add_table_column('stk_io_bill', 'his_storage_dept_id', 'varchar(128)', '?????????? storageDeptId', NULL);
/
CALL add_table_column('stk_io_bill', 'his_pharmacy_dept_id', 'varchar(128)', '?????????? pharmacyDeptId', NULL);
/
CALL add_table_column('stk_io_bill', 'his_spd_main_id', 'varchar(64)', '2.5.41 spdMainId', NULL);
/
CALL add_table_column('stk_io_bill', 'his_save_correlation_flag', 'char(1)', '2.5.41 saveCorrelationFlag ???1', '1');
/
CALL add_table_column('stk_io_bill', 'his_is_return_to_supplier', 'char(1)', '2.5.42 isReturnToSupplier ???1', '1');
/
CALL add_table_column('stk_io_bill', 'his_push_status', 'varchar(16)', 'HIS???????????? 0??????1????2??????3??', NULL);
/
CALL add_table_column('stk_io_bill', 'his_push_time', 'datetime', 'HIS?????????????????', NULL);
/
CALL add_table_column('stk_io_bill', 'his_push_msg', 'varchar(500)', 'HIS??????????????', NULL);
/
CALL add_table_column('stk_io_bill', 'his_trace_id', 'varchar(64)', 'HIS traceId', NULL);
/
CALL add_table_column('stk_io_bill_entry', 'his_memo', 'varchar(128)', 'HIS???????????? memo', NULL);
/
CALL add_table_column('stk_io_bill_entry', 'his_spd_detail_id', 'varchar(64)', '2.5.41 spdDetailId??{billId}:{entryId}??? MsunHisConstants??', NULL);
/
CALL add_table_column('stk_io_bill_entry', 'his_pharmacy_stock_id', 'varchar(64)', '2.5.41?????? pharmacyStockId', NULL);
/
CALL add_table_column('stk_io_bill_entry', 'his_storage_stock_id', 'varchar(64)', '??????? storageStockId', NULL);
/
CALL add_table_column('stk_io_bill_entry', 'his_stock_query_id', 'varchar(64)', '??????? stockQueryId', NULL);
/
CALL add_table_column('stk_io_bill_entry', 'buy_price', 'decimal(18,6)', '???(??????)', NULL);
/
CALL add_table_column('stk_io_bill_entry', 'retail_price', 'decimal(18,6)', '???????(??????)', NULL);
/
CALL add_table_column('stk_io_bill_entry', 'invoice_code', 'varchar(128)', '?????????', NULL);
/
CALL add_table_column('stk_io_bill_entry', 'his_push_status', 'varchar(16)', '???HIS????????????', NULL);
/
CALL add_table_column('stk_io_bill_entry', 'his_push_msg', 'varchar(500)', '???HIS??????????', NULL);
/
CALL add_table_column('stk_io_bill_entry', 'his_drug_id', 'varchar(64)', '?????????? drugId', NULL);
/
CALL add_table_column('stk_io_bill_entry', 'his_drug_spec_packing_id', 'varchar(64)', '?????????? drugSpecPackingId', NULL);
/
CALL add_table_column('stk_dep_inventory', 'his_pharmacy_stock_id', 'varchar(128)', '??????????? pharmacyStockId', NULL);
/
CALL add_table_column('stk_dep_inventory', 'his_stock_query_id', 'varchar(128)', 'HIS???????ID', NULL);
/
CALL add_table_column('stk_dep_inventory', 'his_storage_stock_id', 'varchar(128)', 'HIS???????ID', NULL);
/

-- ========== ?????????????????????????????????????????? SaaS ??????????????????????==========
UPDATE sys_role SET role_name = '????????????' WHERE role_key = 'tenant_admin' AND role_name = '???????????';
/
UPDATE sys_user SET nick_name = '????????????' WHERE user_name = 'super_01' AND nick_name = '???????????';
/
-- ========== ????????????????????????????????????????????????????????????post_code/group_key ?? super??==========
UPDATE sys_post SET post_name = '????????????' WHERE post_code = 'super' AND post_name IN ('????????', '??????');
/
UPDATE sb_work_group SET group_name = '????????????' WHERE group_key = 'super' AND group_name IN ('????????', '??????');
/

-- ========== ???????????????????HIS ????????????????? dept_batch_consume_entry_id??????? NULL ==========
ALTER TABLE `gz_high_consume_confirm_line`
  MODIFY COLUMN `dept_batch_consume_entry_id` bigint DEFAULT NULL COMMENT '??????????ID????????';
/

-- ========== ???????????audit_date ?? datetime ??????????????? ==========
ALTER TABLE `gz_traceability`
  MODIFY COLUMN `audit_date` datetime DEFAULT NULL COMMENT '????????';
/
UPDATE `gz_traceability`
SET `audit_date` = `create_time`
WHERE `create_time` IS NOT NULL
  AND (`audit_date` IS NULL OR TIME(CAST(`audit_date` AS DATETIME)) = '00:00:00');
/

-- ========== ?????????????????????????????????/?????/????????????==========
CALL add_table_column('stk_io_bill', 'print_date', 'datetime', '???????????????', NULL);
/
CALL add_table_column('stk_io_bill', 'print_person', 'varchar(64)', '??????????', NULL);
/

-- ???????????????????????????????????????
CALL add_table_column('fd_warehouse', 'is_settlement_warehouse', 'tinyint', '???????????? 0?1??????????????????????', '0');
/
CALL add_table_column('fd_warehouse', 'require_produce_date', 'tinyint', '?????????????????? 0?1?', '1');
/
CALL add_table_column('fd_warehouse', 'require_expiry_date', 'tinyint', '???????????????? 0?1?', '1');
/
CALL add_table_column('fd_warehouse', 'require_batch_no', 'tinyint', '?????????????? 0?1?', '1');
/

-- ========== ????????????/??????????????????+?????????????????? ==========
SET @idx_exists := (
  SELECT COUNT(1) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'gz_shipment' AND index_name = 'idx_gz_shipment_tenant_ct'
);
/
SET @ddl := IF(@idx_exists = 0,
  'CREATE INDEX idx_gz_shipment_tenant_ct ON gz_shipment (tenant_id, create_time)',
  'SELECT 1');
/
PREPARE stmt_gz_ship_ct FROM @ddl;
/
EXECUTE stmt_gz_ship_ct;
/
DEALLOCATE PREPARE stmt_gz_ship_ct;
/
SET @idx_exists := (
  SELECT COUNT(1) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'gz_shipment' AND index_name = 'idx_gz_shipment_tenant_ad'
);
/
SET @ddl := IF(@idx_exists = 0,
  'CREATE INDEX idx_gz_shipment_tenant_ad ON gz_shipment (tenant_id, audit_date)',
  'SELECT 1');
/
PREPARE stmt_gz_ship_ad FROM @ddl;
/
EXECUTE stmt_gz_ship_ad;
/
DEALLOCATE PREPARE stmt_gz_ship_ad;
/
SET @idx_exists := (
  SELECT COUNT(1) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'gz_refund_stock' AND index_name = 'idx_gz_refund_stock_tenant_ct'
);
/
SET @ddl := IF(@idx_exists = 0,
  'CREATE INDEX idx_gz_refund_stock_tenant_ct ON gz_refund_stock (tenant_id, create_time)',
  'SELECT 1');
/
PREPARE stmt_gz_rstk_ct FROM @ddl;
/
EXECUTE stmt_gz_rstk_ct;
/
DEALLOCATE PREPARE stmt_gz_rstk_ct;
/
SET @idx_exists := (
  SELECT COUNT(1) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'gz_refund_stock' AND index_name = 'idx_gz_refund_stock_tenant_ad'
);
/
SET @ddl := IF(@idx_exists = 0,
  'CREATE INDEX idx_gz_refund_stock_tenant_ad ON gz_refund_stock (tenant_id, audit_date)',
  'SELECT 1');
/
PREPARE stmt_gz_rstk_ad FROM @ddl;
/
EXECUTE stmt_gz_rstk_ad;
/
DEALLOCATE PREPARE stmt_gz_rstk_ad;
/
SET @idx_exists := (
  SELECT COUNT(1) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'gz_shipment_entry' AND index_name = 'idx_gz_shipment_entry_code'
);
/
SET @ddl := IF(@idx_exists = 0,
  'CREATE INDEX idx_gz_shipment_entry_code ON gz_shipment_entry (in_hospital_code)',
  'SELECT 1');
/
PREPARE stmt_gz_ship_entry_code FROM @ddl;
/
EXECUTE stmt_gz_ship_entry_code;
/
DEALLOCATE PREPARE stmt_gz_ship_entry_code;
/
SET @idx_exists := (
  SELECT COUNT(1) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'gz_refund_stock_entry' AND index_name = 'idx_gz_refund_stock_entry_code'
);
/
SET @ddl := IF(@idx_exists = 0,
  'CREATE INDEX idx_gz_refund_stock_entry_code ON gz_refund_stock_entry (in_hospital_code)',
  'SELECT 1');
/
PREPARE stmt_gz_rstk_entry_code FROM @ddl;
/
EXECUTE stmt_gz_rstk_entry_code;
/
DEALLOCATE PREPARE stmt_gz_rstk_entry_code;
/

-- ========== HV-B-002 ????????????????????????????????????==========
CALL add_table_column('his_mirror_consume_link', 'instant_io_audit_status', 'tinyint NOT NULL', '?????????? 0???? 1??? 2???????', '0');
/
CALL add_table_column('his_mirror_consume_link', 'instant_io_audit_by', 'varchar(64)', '???????????', NULL);
/
CALL add_table_column('his_mirror_consume_link', 'instant_io_audit_time', 'datetime', '????????????????', NULL);
/
-- ????????????????????????????????????
ALTER TABLE `gz_high_consume_confirm`
  MODIFY COLUMN `warehouse_id` bigint DEFAULT NULL COMMENT '????????ID????????????????????????????';
/
-- ??????????????????????????????????? ??? ???????????/??????????????
UPDATE his_mirror_consume_link l
INNER JOIN gz_high_consume_confirm c
  ON c.id = l.confirm_id AND c.tenant_id = l.tenant_id AND ifnull(c.del_flag, 0) = 0
SET l.instant_io_audit_status = 1,
    l.instant_io_audit_by = c.confirm_by,
    l.instant_io_audit_time = c.confirm_time
WHERE ifnull(l.del_flag, 0) = 0
  AND ifnull(l.confirm_status, 0) = 1
  AND ifnull(l.instant_io_audit_status, 0) = 0
  AND EXISTS (
    SELECT 1 FROM gz_high_consume_confirm_bill b
    WHERE b.confirm_id = l.confirm_id
      AND b.tenant_id = l.tenant_id
      AND ifnull(b.del_flag, 0) = 0
      AND b.bill_type IN (101, 201)
  );
/

-- ========== ???????????????????????????? ==========
CALL add_table_column('fd_material', 'jc_type_id', 'bigint', '??????????ID??????? fd_jc_type.id??', NULL);
/

-- ========== SPD-F-001???????/?????????????????????? ==========
CALL add_table_column('purchase_order_entry', 'order_no', 'varchar(64)', '??????????????? order_no??', NULL);
/
CALL add_table_column('purchase_plan_entry', 'plan_no', 'varchar(64)', '???????????????? plan_no??', NULL);
/
CALL add_table_column('bas_apply_entry', 'apply_bill_no', 'varchar(64)', '????????????????? apply_bill_no??', NULL);
/
CALL add_table_column('dep_purchase_apply_agg_entry', 'purchase_bill_no', 'varchar(64)', '?????????????????????', NULL);
/
CALL add_table_column('gz_dep_apply_entry', 'apply_bill_no', 'varchar(64)', '????????????????? apply_bill_no??', NULL);
/
CALL add_table_column('gz_traceability_entry', 'trace_no', 'varchar(64)', '?????????????? trace_no??', NULL);
/
CALL add_table_column('new_product_apply_entry', 'apply_no', 'varchar(64)', '???????????????? apply_no??', NULL);
/
CALL add_table_column('new_product_apply_detail', 'apply_no', 'varchar(64)', '???????????????? apply_no??', NULL);
/
CALL add_table_column('purchase_forecast_entry', 'task_no', 'varchar(64)', '??????????????????', NULL);
/
CALL add_table_column('purchase_plan_entry_apply', 'purchase_plan_id', 'bigint(20)', '??????????ID', NULL);
/
CALL add_table_column('purchase_plan_entry_apply', 'plan_no', 'varchar(64)', '???????????', NULL);
/
CALL add_table_column('purchase_plan_entry_apply', 'apply_bill_no', 'varchar(64)', '???????????', NULL);
/
CALL add_table_column('stk_initial_import_entry', 'bill_no', 'varchar(64)', '?????????????????? bill_no??', NULL);
/
CALL add_table_column('stk_io_profit_loss_entry', 'bill_no', 'varchar(64)', '???????????????? bill_no??', NULL);
/
-- ??????????????????????????
UPDATE purchase_order_entry e INNER JOIN purchase_order p ON e.parent_id = p.id
SET e.order_no = p.order_no
WHERE (e.order_no IS NULL OR TRIM(e.order_no) = '') AND p.order_no IS NOT NULL AND TRIM(p.order_no) != '';
/
UPDATE purchase_plan_entry e INNER JOIN purchase_plan p ON e.parent_id = p.id
SET e.plan_no = p.plan_no
WHERE (e.plan_no IS NULL OR TRIM(e.plan_no) = '') AND p.plan_no IS NOT NULL AND TRIM(p.plan_no) != '';
/
UPDATE bas_apply_entry e INNER JOIN bas_apply p ON e.paren_id = p.id
SET e.apply_bill_no = p.apply_bill_no
WHERE (e.apply_bill_no IS NULL OR TRIM(e.apply_bill_no) = '') AND p.apply_bill_no IS NOT NULL AND TRIM(p.apply_bill_no) != '';
/
UPDATE dep_purchase_apply_agg_entry e INNER JOIN dep_purchase_apply_agg p ON e.parent_id = p.id
SET e.purchase_bill_no = p.purchase_bill_no
WHERE (e.purchase_bill_no IS NULL OR TRIM(e.purchase_bill_no) = '') AND p.purchase_bill_no IS NOT NULL AND TRIM(p.purchase_bill_no) != '';
/
UPDATE gz_dep_apply_entry e INNER JOIN gz_dep_apply p ON e.paren_id = p.id
SET e.apply_bill_no = p.apply_bill_no
WHERE (e.apply_bill_no IS NULL OR TRIM(e.apply_bill_no) = '') AND p.apply_bill_no IS NOT NULL AND TRIM(p.apply_bill_no) != '';
/
UPDATE gz_traceability_entry e INNER JOIN gz_traceability p ON e.parent_id = p.id
SET e.trace_no = p.trace_no
WHERE (e.trace_no IS NULL OR TRIM(e.trace_no) = '') AND p.trace_no IS NOT NULL AND TRIM(p.trace_no) != '';
/
UPDATE new_product_apply_entry e INNER JOIN new_product_apply p ON e.parent_id = p.id
SET e.apply_no = p.apply_no
WHERE (e.apply_no IS NULL OR TRIM(e.apply_no) = '') AND p.apply_no IS NOT NULL AND TRIM(p.apply_no) != '';
/
UPDATE new_product_apply_detail d INNER JOIN new_product_apply p ON d.parent_id = p.id
SET d.apply_no = p.apply_no
WHERE (d.apply_no IS NULL OR TRIM(d.apply_no) = '') AND p.apply_no IS NOT NULL AND TRIM(p.apply_no) != '';
/
UPDATE purchase_forecast_entry e INNER JOIN purchase_forecast_task t ON e.task_id = t.id
SET e.task_no = t.task_no
WHERE (e.task_no IS NULL OR TRIM(e.task_no) = '') AND t.task_no IS NOT NULL AND TRIM(t.task_no) != '';
/
UPDATE purchase_plan_entry_apply r
INNER JOIN purchase_plan_entry pe ON r.purchase_plan_entry_id = pe.id
INNER JOIN purchase_plan pp ON pe.parent_id = pp.id
INNER JOIN bas_apply_entry ae ON r.bas_apply_entry_id = ae.id
INNER JOIN bas_apply ba ON ae.paren_id = ba.id
SET r.purchase_plan_id = pp.id, r.plan_no = pp.plan_no, r.apply_bill_no = ba.apply_bill_no
WHERE (r.plan_no IS NULL OR TRIM(r.plan_no) = '') OR (r.apply_bill_no IS NULL OR TRIM(r.apply_bill_no) = '');
/
UPDATE stk_initial_import_entry e INNER JOIN stk_initial_import p ON e.paren_id = p.id
SET e.bill_no = p.bill_no
WHERE (e.bill_no IS NULL OR TRIM(e.bill_no) = '') AND p.bill_no IS NOT NULL AND TRIM(p.bill_no) != '';
/
UPDATE stk_io_profit_loss_entry e INNER JOIN stk_io_profit_loss p ON e.paren_id = p.id
SET e.bill_no = p.bill_no
WHERE (e.bill_no IS NULL OR TRIM(e.bill_no) = '') AND p.bill_no IS NOT NULL AND TRIM(p.bill_no) != '';
/
UPDATE gz_order_entry e INNER JOIN gz_order p ON e.paren_id = p.id
SET e.bill_no = p.order_no
WHERE (e.bill_no IS NULL OR TRIM(e.bill_no) = '') AND p.order_no IS NOT NULL AND TRIM(p.order_no) != '';
/
UPDATE stk_io_bill_entry e INNER JOIN stk_io_bill p ON e.paren_id = p.id
SET e.bill_no = p.bill_no
WHERE (e.bill_no IS NULL OR TRIM(e.bill_no) = '') AND p.bill_no IS NOT NULL AND TRIM(p.bill_no) != '';
/

-- ========== ?????????????????????????????/????????????????????????==========
-- ?? foundation/material/index ?????????????????????????????????????????????????????????????????????? hc_customer_menu ????
UPDATE sys_menu m
INNER JOIN (
  SELECT menu_id FROM sys_menu WHERE menu_name = '??????????' AND menu_type = 'M'
  UNION
  SELECT menu_id FROM sys_menu WHERE perms = 'foundation:material:list' AND menu_type = 'C'
  UNION
  SELECT c.menu_id FROM sys_menu c
  INNER JOIN sys_menu p ON p.menu_id = c.parent_id AND p.perms = 'foundation:material:list' AND p.menu_type = 'C'
) t ON t.menu_id = m.menu_id
SET m.default_open_to_customer = '1',
    m.update_time = NOW()
WHERE IFNULL(m.status, '0') = '0'
  AND (m.is_platform IS NULL OR m.is_platform != '1')
  AND (m.default_open_to_customer IS NULL OR m.default_open_to_customer != '1');
/
INSERT INTO hc_customer_menu (tenant_id, menu_id, status, is_enabled, create_by, create_time)
SELECT c.customer_id, m.menu_id, '0', '1', 'admin', NOW()
FROM sb_customer c
JOIN (
  SELECT menu_id FROM sys_menu WHERE menu_name = '??????????' AND menu_type = 'M'
  UNION
  SELECT menu_id FROM sys_menu WHERE perms = 'foundation:material:list' AND menu_type = 'C'
  UNION
  SELECT c2.menu_id FROM sys_menu c2
  INNER JOIN sys_menu p ON p.menu_id = c2.parent_id AND p.perms = 'foundation:material:list' AND p.menu_type = 'C'
) m
WHERE IFNULL(c.hc_status, '0') = '0'
  AND NOT EXISTS (
    SELECT 1 FROM hc_customer_menu h
    WHERE h.tenant_id = c.customer_id AND h.menu_id = m.menu_id
  );
/
-- ??????????????????????????????????????????????????????+??????+???????? sys_user_menu??????????????
INSERT INTO sys_user_menu (user_id, menu_id, tenant_id)
SELECT DISTINCT um.user_id, tgt.menu_id, um.tenant_id
FROM sys_user_menu um
INNER JOIN sys_menu sibling ON sibling.menu_id = um.menu_id AND sibling.menu_type = 'C'
INNER JOIN sys_menu foundation ON foundation.menu_id = sibling.parent_id
  AND foundation.menu_name = '??????????' AND foundation.menu_type = 'M'
INNER JOIN (
  SELECT menu_id FROM sys_menu WHERE menu_name = '??????????' AND menu_type = 'M'
  UNION
  SELECT menu_id FROM sys_menu WHERE perms = 'foundation:material:list' AND menu_type = 'C'
  UNION
  SELECT c2.menu_id FROM sys_menu c2
  INNER JOIN sys_menu p ON p.menu_id = c2.parent_id AND p.perms = 'foundation:material:list' AND p.menu_type = 'C'
) tgt
WHERE um.tenant_id IS NOT NULL AND TRIM(um.tenant_id) != ''
  AND NOT EXISTS (
    SELECT 1 FROM sys_user_menu x
    WHERE x.user_id = um.user_id AND x.menu_id = tgt.menu_id
  );
/
-- ????? super ???????????????????????????????????????????
INSERT INTO sys_post_menu (post_id, menu_id, tenant_id)
SELECT p.post_id, m.menu_id, p.tenant_id
FROM sys_post p
JOIN (
  SELECT menu_id FROM sys_menu WHERE menu_name = '??????????' AND menu_type = 'M'
  UNION
  SELECT menu_id FROM sys_menu WHERE perms = 'foundation:material:list' AND menu_type = 'C'
  UNION
  SELECT c2.menu_id FROM sys_menu c2
  INNER JOIN sys_menu p2 ON p2.menu_id = c2.parent_id AND p2.perms = 'foundation:material:list' AND p2.menu_type = 'C'
) m
WHERE IFNULL(p.status, '0') = '0'
  AND p.post_code = 'super'
  AND p.tenant_id IS NOT NULL AND TRIM(p.tenant_id) != ''
  AND EXISTS (SELECT 1 FROM sb_customer c WHERE c.customer_id = p.tenant_id AND IFNULL(c.hc_status, '0') = '0')
  AND NOT EXISTS (
    SELECT 1 FROM sys_post_menu x
    WHERE x.post_id = p.post_id AND x.menu_id = m.menu_id
  );
/

-- ========== SYS-F-002 ???????????sb_customer ????? hc_status ?? ==========
CREATE TABLE IF NOT EXISTS `sb_customer_money_scale_audit` (
  `audit_id` char(36) NOT NULL COMMENT '????UUID7',
  `customer_id` char(36) NOT NULL COMMENT '????ID',
  `price_decimal_places` tinyint NOT NULL COMMENT '??????????????',
  `amount_decimal_places` tinyint NOT NULL COMMENT '???????????????',
  `money_round_mode` varchar(16) NOT NULL DEFAULT 'HALF_UP' COMMENT '??????????????',
  `audit_status` char(1) NOT NULL DEFAULT '0' COMMENT '0??? 1????? 2????',
  `apply_by` varchar(64) DEFAULT '' COMMENT '?????',
  `apply_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '??????????',
  `apply_remark` varchar(500) DEFAULT NULL COMMENT '????????',
  `audit_by` varchar(64) DEFAULT NULL COMMENT '???',
  `audit_time` datetime DEFAULT NULL COMMENT '????????',
  `audit_remark` varchar(500) DEFAULT NULL COMMENT '??????/??????????',
  `old_price_decimal_places` tinyint DEFAULT NULL COMMENT '??????????????????',
  `old_amount_decimal_places` tinyint DEFAULT NULL COMMENT '???????????????????',
  `old_money_round_mode` varchar(16) DEFAULT NULL COMMENT '????????????????????',
  PRIMARY KEY (`audit_id`),
  KEY `idx_money_scale_audit_customer` (`customer_id`),
  KEY `idx_money_scale_audit_status` (`audit_status`, `apply_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='????????????????????';
/

-- ========== PC-F-003??HIS ?????????????????????? ==========
CREATE TABLE IF NOT EXISTS `his_mirror_process_log` (
  `id` varchar(36) NOT NULL COMMENT '????UUID7',
  `tenant_id` varchar(36) NOT NULL COMMENT '?????ID',
  `visit_kind` varchar(16) NOT NULL COMMENT 'INPATIENT/OUTPATIENT',
  `mirror_row_id` varchar(36) NOT NULL COMMENT '?????????? his_*_charge_mirror.id',
  `operation` varchar(32) NOT NULL COMMENT 'LOW_CONSUME/LOW_WRITE_OFF/HIGH_CONSUME',
  `outcome` varchar(16) NOT NULL COMMENT 'SUCCESS/FAIL',
  `process_type` varchar(16) DEFAULT NULL COMMENT 'LOW_VALUE/HIGH_VALUE',
  `situation` varchar(500) DEFAULT NULL COMMENT '??????????/????????',
  `process_party` varchar(32) DEFAULT NULL COMMENT '??????????/??????????',
  `process_by` varchar(64) DEFAULT NULL COMMENT '??????',
  `process_time` datetime NOT NULL COMMENT '???????????',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '?????????',
  PRIMARY KEY (`id`),
  KEY `idx_hmpl_mirror_time` (`tenant_id`, `visit_kind`, `mirror_row_id`, `process_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='HIS??????????????????????';
/

-- ?????????????????/???????/????????????????? keys??
CALL add_table_column('sys_user', 'message_reminder_keys', 'varchar(128)', '??????????keys(warehouse,department,data)', NULL);
/
CALL add_table_column('sys_post', 'message_reminder_keys', 'varchar(128)', '??????????keys(warehouse,department,data)', NULL);
/

-- ========== SCHEMA-DIFF 2026-10-15 vs aspt：table.sql 有、存量库缺列 ==========
-- 比对脚本：docs/sql/SCHEMA-DIFF-aspt-2026-10-15.md
CALL add_table_column('bas_apply', 'delete_by', 'varchar(64)', 'delete by', NULL);
/
CALL add_table_column('bas_apply', 'delete_time', 'datetime', 'delete time', NULL);
/
CALL add_table_column('fin_invoice', 'delete_by', 'varchar(64)', 'delete by', NULL);
/
CALL add_table_column('fin_invoice', 'delete_time', 'datetime', 'delete time', NULL);
/
CALL add_table_column('new_product_apply', 'user_id', 'bigint(20)', 'applicant user id', NULL);
/
CALL add_table_column('new_product_apply_detail', 'entry_id', 'bigint(20)', 'entry id', NULL);
/
CALL add_table_column('new_product_apply_detail', 'field_name', 'varchar(64)', 'field name', NULL);
/
CALL add_table_column('new_product_apply_detail', 'field_value', 'varchar(500)', 'field value', NULL);
/
CALL add_table_column('new_product_apply_detail', 'del_flag', 'int', 'delete flag', '0');
/
CALL add_table_column('new_product_apply_entry', 'del_flag', 'int', 'delete flag', '0');
/

-- 发票时间：date → varchar(64)，允许非严格日期文本录入（SqlInitRunner 更新重启自动执行）
ALTER TABLE `stk_io_bill`
  MODIFY COLUMN `invoice_time` varchar(64) DEFAULT NULL COMMENT '发票时间';
/

-- 高值核销确认列表加速索引（SqlInitRunner 更新重启自动执行；已存在则跳过）
SET @idx_hmcl_trace := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'his_mirror_consume_link' AND index_name = 'idx_hmcl_tenant_confirm_trace'
);
/
SET @sql_hmcl_trace := IF(@idx_hmcl_trace = 0,
  'ALTER TABLE his_mirror_consume_link ADD INDEX idx_hmcl_tenant_confirm_trace (tenant_id, confirm_status, del_flag, gz_dep_inventory_id, traceability_id)',
  'SELECT 1');
/
PREPARE stmt_hmcl_trace FROM @sql_hmcl_trace;
/
EXECUTE stmt_hmcl_trace;
/
DEALLOCATE PREPARE stmt_hmcl_trace;
/
SET @idx_hmcl_legacy := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'his_mirror_consume_link' AND index_name = 'idx_hmcl_tenant_confirm_legacy'
);
/
SET @sql_hmcl_legacy := IF(@idx_hmcl_legacy = 0,
  'ALTER TABLE his_mirror_consume_link ADD INDEX idx_hmcl_tenant_confirm_legacy (tenant_id, confirm_status, del_flag, gz_dep_inventory_id, dept_batch_consume_id)',
  'SELECT 1');
/
PREPARE stmt_hmcl_legacy FROM @sql_hmcl_legacy;
/
EXECUTE stmt_hmcl_legacy;
/
DEALLOCATE PREPARE stmt_hmcl_legacy;
/
SET @idx_gz_tr_ctime := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'gz_traceability' AND index_name = 'idx_gz_tr_list_ctime'
);
/
SET @sql_gz_tr_ctime := IF(@idx_gz_tr_ctime = 0,
  'ALTER TABLE gz_traceability ADD INDEX idx_gz_tr_list_ctime (tenant_id, trace_source, order_status, del_flag, create_time)',
  'SELECT 1');
/
PREPARE stmt_gz_tr_ctime FROM @sql_gz_tr_ctime;
/
EXECUTE stmt_gz_tr_ctime;
/
DEALLOCATE PREPARE stmt_gz_tr_ctime;
/

-- 高值扫描核销/患者收费统一镜像列表：按 value_level + charge_at 加速（SqlInitRunner 幂等）
SET @idx_hpcm_vl_at := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'his_patient_charge_mirror_unified' AND index_name = 'idx_hpcm_unified_tenant_vl_at'
);
/
SET @sql_hpcm_vl_at := IF(@idx_hpcm_vl_at = 0,
  'ALTER TABLE his_patient_charge_mirror_unified ADD INDEX idx_hpcm_unified_tenant_vl_at (tenant_id, value_level, charge_at)',
  'SELECT 1');
/
PREPARE stmt_hpcm_vl_at FROM @sql_hpcm_vl_at;
/
EXECUTE stmt_hpcm_vl_at;
/
DEALLOCATE PREPARE stmt_hpcm_vl_at;
/

-- 待核销支路：按租户+计费时间扫（拆分支后 pending 段用）
SET @idx_hpcm_tenant_at := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'his_patient_charge_mirror_unified' AND index_name = 'idx_hpcm_unified_tenant_at'
);
/
SET @sql_hpcm_tenant_at := IF(@idx_hpcm_tenant_at = 0,
  'ALTER TABLE his_patient_charge_mirror_unified ADD INDEX idx_hpcm_unified_tenant_at (tenant_id, charge_at)',
  'SELECT 1');
/
PREPARE stmt_hpcm_tenant_at FROM @sql_hpcm_tenant_at;
/
EXECUTE stmt_hpcm_tenant_at;
/
DEALLOCATE PREPARE stmt_hpcm_tenant_at;
/

-- ========== HV-F-006 高值冲销生成反向计费单 ==========
CALL add_table_column('gz_traceability', 'reverse_flag', 'tinyint NOT NULL', '是否冲销反向单 0否 1是', '0');
/
CALL add_table_column('gz_traceability', 'reverse_of_trace_id', 'bigint', '冲销对应的原计费单ID', NULL);
/
CALL add_table_column('gz_traceability', 'reverse_of_trace_no', 'varchar(50)', '冲销对应的原计费单号', NULL);
/

-- ========== HV-F-007 高值整单冲销 + 冲销留痕 + 即入即出按明细反向（方案X） ==========
CALL add_table_column('his_mirror_consume_link', 'write_off_status', 'tinyint NOT NULL', '高值冲销状态 0未冲销 1已冲销', '0');
/
CALL add_table_column('his_mirror_consume_link', 'write_off_by', 'varchar(64)', '冲销人', NULL);
/
CALL add_table_column('his_mirror_consume_link', 'write_off_time', 'datetime', '冲销时间', NULL);
/
CALL add_table_column('his_mirror_consume_link', 'write_off_bill_no', 'varchar(50)', '反向计费单号', NULL);
/
CALL add_table_column('his_mirror_consume_link', 'io_return_goods_bill_no', 'varchar(64)', '按明细生成的即入即出退货单号(301)', NULL);
/
CALL add_table_column('his_mirror_consume_link', 'io_return_depot_bill_no', 'varchar(64)', '按明细生成的即入即出退库单号(401)', NULL);
/
CALL add_table_column('gz_traceability', 'write_off_status', 'tinyint NOT NULL', '正向单冲销状态 0未冲销 1已冲销', '0');
/
CALL add_table_column('gz_traceability', 'write_off_by', 'varchar(64)', '冲销人', NULL);
/
CALL add_table_column('gz_traceability', 'write_off_time', 'datetime', '冲销时间', NULL);
/
CALL add_table_column('gz_traceability', 'write_off_bill_no', 'varchar(50)', '反向计费单号', NULL);
/
CALL add_table_column('gz_traceability_entry', 'src_consume_link_id', 'varchar(36)', '反向明细对应的原消耗关联ID(his_mirror_consume_link.id)', NULL);
/
CALL add_table_column('gz_high_consume_confirm_bill', 'link_scoped', 'tinyint NOT NULL', '1=按明细生成的反向单(301/401) 0=按确认批次', '0');
/
SET @idx_hmcl_trace_id := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'his_mirror_consume_link' AND index_name = 'idx_hmcl_trace_id'
);
/
SET @sql_hmcl_trace_id := IF(@idx_hmcl_trace_id = 0,
  'ALTER TABLE his_mirror_consume_link ADD INDEX idx_hmcl_trace_id (tenant_id, traceability_id)',
  'SELECT 1');
/
PREPARE stmt_hmcl_trace_id FROM @sql_hmcl_trace_id;
/
EXECUTE stmt_hmcl_trace_id;
/
DEALLOCATE PREPARE stmt_hmcl_trace_id;
/
-- 历史反向计费单明细改为负数（HV-F-006 曾以正数落库；仅处理正数，重复执行无影响）
UPDATE gz_traceability_entry te
INNER JOIN gz_traceability t ON t.id = te.parent_id
SET te.quantity = -ABS(te.quantity)
WHERE IFNULL(t.reverse_flag, 0) = 1
  AND te.quantity > 0;
/
-- 已冲销的高值关联补写冲销状态（冲销 = 全额返还 + 软删）
UPDATE his_mirror_consume_link l
LEFT JOIN gz_traceability r ON r.tenant_id = l.tenant_id
  AND r.reverse_of_trace_id = l.traceability_id
  AND IFNULL(r.reverse_flag, 0) = 1
  AND IFNULL(r.del_flag, 0) = 0
SET l.write_off_status = 1,
    l.write_off_by = COALESCE(l.delete_by, l.update_by),
    l.write_off_time = COALESCE(l.delete_time, l.update_time),
    l.write_off_bill_no = r.trace_no
WHERE l.del_flag = 1
  AND l.gz_dep_inventory_id IS NOT NULL
  AND l.alloc_qty > 0
  AND l.returned_qty >= l.alloc_qty
  AND l.write_off_status = 0;
/
-- 正向计费单：存在有效反向单即视为已冲销
UPDATE gz_traceability t
INNER JOIN gz_traceability r ON r.tenant_id = t.tenant_id
  AND r.reverse_of_trace_id = t.id
  AND IFNULL(r.reverse_flag, 0) = 1
  AND IFNULL(r.del_flag, 0) = 0
SET t.write_off_status = 1,
    t.write_off_by = r.create_by,
    t.write_off_time = r.create_time,
    t.write_off_bill_no = r.trace_no
WHERE IFNULL(t.reverse_flag, 0) = 0
  AND t.write_off_status = 0;
/
-- ========== SCHEMA-GAP 2026-11-07: public-only DDL merge into column.sql ==========
CALL add_table_column('fd_warehouse', 'inbound_expiry_warn_days', 'int', 'inbound expiry warn days', '60');
/
CALL add_table_column('bas_apply_template', 'template_type', 'varchar(10)', 'template type SL/SG', 'SL');
/
CALL add_table_column('bas_apply_template_entry', 'warehouse_id', 'bigint', 'warehouse id for SG template', NULL);
/
CALL add_table_column('purchase_price_adjust', 'adjust_reason', 'varchar(500)', 'adjust reason', NULL);
/
UPDATE bas_apply_template SET template_type = 'SL' WHERE template_type IS NULL OR template_type = '';
/
-- 仓库入库开关/临近天数缺省回填（与 *_public.sql 一致，可重复执行）
UPDATE fd_warehouse
SET require_produce_date = COALESCE(require_produce_date, 1),
    require_expiry_date = COALESCE(require_expiry_date, 1),
    require_batch_no = COALESCE(require_batch_no, 1),
    inbound_expiry_warn_days = COALESCE(inbound_expiry_warn_days, 60)
WHERE del_flag IS NULL OR del_flag != 1;
/

-- 出入库列表复合索引（tenant+bill_type+del_flag+bill_date；与 fix_stk_io_bill_list_indexes.sql 对齐，SqlInitRunner 幂等）
SET @idx_stk_io_bill_list := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'stk_io_bill' AND index_name = 'idx_stk_io_bill_list'
);
/
SET @sql_stk_io_bill_list := IF(@idx_stk_io_bill_list = 0,
  'ALTER TABLE stk_io_bill ADD INDEX idx_stk_io_bill_list (tenant_id, bill_type, del_flag, bill_date)',
  'SELECT 1');
/
PREPARE stmt_stk_io_bill_list FROM @sql_stk_io_bill_list;
/
EXECUTE stmt_stk_io_bill_list;
/
DEALLOCATE PREPARE stmt_stk_io_bill_list;
/

-- ========== WH-X-005 2026-11-07: scrap entry batch_number (生产批号) ==========
CALL add_table_column('stk_scrap_bill_entry', 'batch_number', 'varchar(64)', 'batch number', NULL);
/

-- ========== SCHEMA-DIFF HS3 2026-11-24：库有脚本无（衡水三院 aspt）=====
-- 对照：docs/sql/SCHEMA-DIFF-aspt-hs3-2026-11-24.json；SqlInitRunner 幂等
/
-- ----- 缺列（CALL add_table_column 幂等） -----
CALL add_table_column('bas_apply', 'del_time', 'datetime', '删除时间', NULL);
/
CALL add_table_column('bas_apply', 'del_by', 'varchar(100)', '删除者', NULL);
/
CALL add_table_column('bas_apply_entry', 'del_time', 'datetime', '删除时间', NULL);
/
CALL add_table_column('bas_apply_entry', 'del_by', 'varchar(100)', '删除者', NULL);
/
CALL add_table_column('fd_factory', 'del_time', 'datetime', '删除时间', NULL);
/
CALL add_table_column('fd_factory', 'del_by', 'varchar(100)', '删除者', NULL);
/
CALL add_table_column('fd_finance_category', 'del_time', 'datetime', '删除时间', NULL);
/
CALL add_table_column('fd_finance_category', 'del_by', 'varchar(100)', '删除者', NULL);
/
CALL add_table_column('fd_supplier', 'del_time', 'datetime', '删除时间', NULL);
/
CALL add_table_column('fd_supplier', 'del_by', 'varchar(100)', '删除者', NULL);
/
CALL add_table_column('fd_warehouse_category', 'del_by', 'varchar(100)', '删除者', NULL);
/
CALL add_table_column('fd_warehouse_category', 'del_time', 'datetime', '删除时间', NULL);
/
CALL add_table_column('fin_invoice', 'title', 'varchar(255)', '发票抬头', NULL);
/
CALL add_table_column('fin_invoice', 'tax_no', 'varchar(64)', '纳税人识别号', NULL);
/
CALL add_table_column('fin_invoice', 'buyer_address_phone', 'varchar(512)', '购方地址电话', NULL);
/
CALL add_table_column('fin_invoice', 'buyer_bank_account', 'varchar(255)', '购方开户行及账号', NULL);
/
CALL add_table_column('fin_invoice', 'seller_address_phone', 'varchar(512)', '销方地址电话', NULL);
/
CALL add_table_column('fin_invoice', 'seller_bank_account', 'varchar(255)', '销方开户行及账号', NULL);
/
CALL add_table_column('new_product_apply', 'audit_date', 'date', '审核日期', NULL);
/
CALL add_table_column('new_product_apply', 'reason_and_benefit', 'varchar(2000)', '申请理由及效益分析', NULL);
/
CALL add_table_column('new_product_apply', 'medical_insurance', 'varchar(10)', '医保(是/否)', NULL);
/
CALL add_table_column('new_product_apply', 'centralized_procurement', 'varchar(10)', '集采(是/否)', NULL);
/
CALL add_table_column('new_product_apply', 'procurement_form', 'varchar(10)', '采购形式(长期/临采)', NULL);
/
CALL add_table_column('new_product_apply', 'platform_price', 'decimal(18,6)', '平台价格', NULL);
/
CALL add_table_column('new_product_apply_detail', 'similar_product', 'varchar(200)', '我院同类产品', NULL);
/
CALL add_table_column('new_product_apply_detail', 'speci', 'varchar(200)', '规格', NULL);
/
CALL add_table_column('new_product_apply_detail', 'model', 'varchar(100)', '型号', NULL);
/
CALL add_table_column('new_product_apply_entry', 'factory_name', 'varchar(200)', '生产厂家', NULL);
/
CALL add_table_column('new_product_apply_entry', 'supplier_name', 'varchar(200)', '供应商', NULL);
/
CALL add_table_column('new_product_apply_entry', 'brand_requirement', 'varchar(200)', '品牌要求', NULL);
/
CALL add_table_column('new_product_apply_entry', 'special_note', 'varchar(500)', '特殊说明', NULL);
/
CALL add_table_column('new_product_apply_entry', 'case_fee_category', 'varchar(200)', '病案费用类别', NULL);
/
CALL add_table_column('purchase_plan', 'pro_person', 'varchar(50)', '采购员', NULL);
/
CALL add_table_column('purchase_plan', 'telephone', 'varchar(20)', '联系电话', NULL);
/
CALL add_table_column('stk_initial_import_entry', 'third_party_detail_id', 'varchar(64)', '第三方系统库存明细ID', NULL);
/
CALL add_table_column('stk_io_bill', 'recipient_name', 'varchar(64)', '领用人姓名', NULL);
/
CALL add_table_column('stk_io_bill_entry', 'del_time', 'datetime', '删除时间', NULL);
/
CALL add_table_column('stk_io_bill_entry', 'del_by', 'varchar(100)', '删除者', NULL);
/
CALL add_table_column('stk_io_profit_loss_entry', 'del_time', 'date', '删除时间', NULL);
/
CALL add_table_column('stk_io_profit_loss_entry', 'del_by', 'varchar(100)', '删除者', NULL);
/
CALL add_table_column('supp_settlement_bill', 'invoice_id', 'varchar(36)', '关联发票ID（fin_invoice.id，UUID7）', NULL);
/
-- ----- 缺索引（幂等 ADD INDEX；仅脚本已管表） -----
SET @idx_hs3_1 := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'fd_location' AND index_name = 'idx_parent_id'
);
/
SET @sql_idx_hs3_1 := IF(@idx_hs3_1 = 0,
  'ALTER TABLE `fd_location` ADD INDEX `idx_parent_id` (`parent_id`)',
  'SELECT 1');
/
PREPARE stmt_idx_hs3_1 FROM @sql_idx_hs3_1;
/
EXECUTE stmt_idx_hs3_1;
/
DEALLOCATE PREPARE stmt_idx_hs3_1;
/
SET @idx_hs3_2 := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'fd_location' AND index_name = 'idx_warehouse_id'
);
/
SET @sql_idx_hs3_2 := IF(@idx_hs3_2 = 0,
  'ALTER TABLE `fd_location` ADD INDEX `idx_warehouse_id` (`warehouse_id`)',
  'SELECT 1');
/
PREPARE stmt_idx_hs3_2 FROM @sql_idx_hs3_2;
/
EXECUTE stmt_idx_hs3_2;
/
DEALLOCATE PREPARE stmt_idx_hs3_2;
/
SET @idx_hs3_3 := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'fd_warehouse_category' AND index_name = 'idx_parent_id'
);
/
SET @sql_idx_hs3_3 := IF(@idx_hs3_3 = 0,
  'ALTER TABLE `fd_warehouse_category` ADD INDEX `idx_parent_id` (`parent_id`)',
  'SELECT 1');
/
PREPARE stmt_idx_hs3_3 FROM @sql_idx_hs3_3;
/
EXECUTE stmt_idx_hs3_3;
/
DEALLOCATE PREPARE stmt_idx_hs3_3;
/
SET @idx_hs3_4 := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'fin_invoice' AND index_name = 'idx_fin_invoice_no'
);
/
SET @sql_idx_hs3_4 := IF(@idx_hs3_4 = 0,
  'ALTER TABLE `fin_invoice` ADD INDEX `idx_fin_invoice_no` (`invoice_no`)',
  'SELECT 1');
/
PREPARE stmt_idx_hs3_4 FROM @sql_idx_hs3_4;
/
EXECUTE stmt_idx_hs3_4;
/
DEALLOCATE PREPARE stmt_idx_hs3_4;
/
SET @idx_hs3_5 := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'gz_patient_info' AND index_name = 'idx_hospital_number'
);
/
SET @sql_idx_hs3_5 := IF(@idx_hs3_5 = 0,
  'ALTER TABLE `gz_patient_info` ADD INDEX `idx_hospital_number` (`hospital_number`)',
  'SELECT 1');
/
PREPARE stmt_idx_hs3_5 FROM @sql_idx_hs3_5;
/
EXECUTE stmt_idx_hs3_5;
/
DEALLOCATE PREPARE stmt_idx_hs3_5;
/
SET @idx_hs3_6 := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'gz_patient_info' AND index_name = 'idx_name'
);
/
SET @sql_idx_hs3_6 := IF(@idx_hs3_6 = 0,
  'ALTER TABLE `gz_patient_info` ADD INDEX `idx_name` (`name`)',
  'SELECT 1');
/
PREPARE stmt_idx_hs3_6 FROM @sql_idx_hs3_6;
/
EXECUTE stmt_idx_hs3_6;
/
DEALLOCATE PREPARE stmt_idx_hs3_6;
/
SET @idx_hs3_7 := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'gz_patient_info' AND index_name = 'uk_medical_record_no'
);
/
SET @sql_idx_hs3_7 := IF(@idx_hs3_7 = 0,
  'ALTER TABLE `gz_patient_info` ADD UNIQUE INDEX `uk_medical_record_no` (`medical_record_no`)',
  'SELECT 1');
/
PREPARE stmt_idx_hs3_7 FROM @sql_idx_hs3_7;
/
EXECUTE stmt_idx_hs3_7;
/
DEALLOCATE PREPARE stmt_idx_hs3_7;
/
SET @idx_hs3_8 := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'gz_traceability' AND index_name = 'idx_hospital_number'
);
/
SET @sql_idx_hs3_8 := IF(@idx_hs3_8 = 0,
  'ALTER TABLE `gz_traceability` ADD INDEX `idx_hospital_number` (`hospital_number`)',
  'SELECT 1');
/
PREPARE stmt_idx_hs3_8 FROM @sql_idx_hs3_8;
/
EXECUTE stmt_idx_hs3_8;
/
DEALLOCATE PREPARE stmt_idx_hs3_8;
/
SET @idx_hs3_9 := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'gz_traceability' AND index_name = 'idx_medical_record_no'
);
/
SET @sql_idx_hs3_9 := IF(@idx_hs3_9 = 0,
  'ALTER TABLE `gz_traceability` ADD INDEX `idx_medical_record_no` (`medical_record_no`)',
  'SELECT 1');
/
PREPARE stmt_idx_hs3_9 FROM @sql_idx_hs3_9;
/
EXECUTE stmt_idx_hs3_9;
/
DEALLOCATE PREPARE stmt_idx_hs3_9;
/
SET @idx_hs3_10 := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'gz_traceability' AND index_name = 'idx_order_status'
);
/
SET @sql_idx_hs3_10 := IF(@idx_hs3_10 = 0,
  'ALTER TABLE `gz_traceability` ADD INDEX `idx_order_status` (`order_status`)',
  'SELECT 1');
/
PREPARE stmt_idx_hs3_10 FROM @sql_idx_hs3_10;
/
EXECUTE stmt_idx_hs3_10;
/
DEALLOCATE PREPARE stmt_idx_hs3_10;
/
SET @idx_hs3_11 := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'gz_traceability' AND index_name = 'uk_trace_no'
);
/
SET @sql_idx_hs3_11 := IF(@idx_hs3_11 = 0,
  'ALTER TABLE `gz_traceability` ADD UNIQUE INDEX `uk_trace_no` (`trace_no`)',
  'SELECT 1');
/
PREPARE stmt_idx_hs3_11 FROM @sql_idx_hs3_11;
/
EXECUTE stmt_idx_hs3_11;
/
DEALLOCATE PREPARE stmt_idx_hs3_11;
/
SET @idx_hs3_12 := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'gz_traceability_entry' AND index_name = 'idx_in_hospital_code'
);
/
SET @sql_idx_hs3_12 := IF(@idx_hs3_12 = 0,
  'ALTER TABLE `gz_traceability_entry` ADD INDEX `idx_in_hospital_code` (`in_hospital_code`)',
  'SELECT 1');
/
PREPARE stmt_idx_hs3_12 FROM @sql_idx_hs3_12;
/
EXECUTE stmt_idx_hs3_12;
/
DEALLOCATE PREPARE stmt_idx_hs3_12;
/
SET @idx_hs3_13 := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'gz_traceability_entry' AND index_name = 'idx_material_id'
);
/
SET @sql_idx_hs3_13 := IF(@idx_hs3_13 = 0,
  'ALTER TABLE `gz_traceability_entry` ADD INDEX `idx_material_id` (`material_id`)',
  'SELECT 1');
/
PREPARE stmt_idx_hs3_13 FROM @sql_idx_hs3_13;
/
EXECUTE stmt_idx_hs3_13;
/
DEALLOCATE PREPARE stmt_idx_hs3_13;
/
SET @idx_hs3_14 := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'gz_traceability_entry' AND index_name = 'idx_parent_id'
);
/
SET @sql_idx_hs3_14 := IF(@idx_hs3_14 = 0,
  'ALTER TABLE `gz_traceability_entry` ADD INDEX `idx_parent_id` (`parent_id`)',
  'SELECT 1');
/
PREPARE stmt_idx_hs3_14 FROM @sql_idx_hs3_14;
/
EXECUTE stmt_idx_hs3_14;
/
DEALLOCATE PREPARE stmt_idx_hs3_14;
/
SET @idx_hs3_15 := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'new_product_apply' AND index_name = 'idx_apply_date'
);
/
SET @sql_idx_hs3_15 := IF(@idx_hs3_15 = 0,
  'ALTER TABLE `new_product_apply` ADD INDEX `idx_apply_date` (`apply_date`)',
  'SELECT 1');
/
PREPARE stmt_idx_hs3_15 FROM @sql_idx_hs3_15;
/
EXECUTE stmt_idx_hs3_15;
/
DEALLOCATE PREPARE stmt_idx_hs3_15;
/
SET @idx_hs3_16 := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'new_product_apply' AND index_name = 'idx_apply_no'
);
/
SET @sql_idx_hs3_16 := IF(@idx_hs3_16 = 0,
  'ALTER TABLE `new_product_apply` ADD INDEX `idx_apply_no` (`apply_no`)',
  'SELECT 1');
/
PREPARE stmt_idx_hs3_16 FROM @sql_idx_hs3_16;
/
EXECUTE stmt_idx_hs3_16;
/
DEALLOCATE PREPARE stmt_idx_hs3_16;
/
SET @idx_hs3_17 := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'new_product_apply' AND index_name = 'idx_apply_status'
);
/
SET @sql_idx_hs3_17 := IF(@idx_hs3_17 = 0,
  'ALTER TABLE `new_product_apply` ADD INDEX `idx_apply_status` (`apply_status`)',
  'SELECT 1');
/
PREPARE stmt_idx_hs3_17 FROM @sql_idx_hs3_17;
/
EXECUTE stmt_idx_hs3_17;
/
DEALLOCATE PREPARE stmt_idx_hs3_17;
/
SET @idx_hs3_18 := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'new_product_apply' AND index_name = 'idx_department_id'
);
/
SET @sql_idx_hs3_18 := IF(@idx_hs3_18 = 0,
  'ALTER TABLE `new_product_apply` ADD INDEX `idx_department_id` (`department_id`)',
  'SELECT 1');
/
PREPARE stmt_idx_hs3_18 FROM @sql_idx_hs3_18;
/
EXECUTE stmt_idx_hs3_18;
/
DEALLOCATE PREPARE stmt_idx_hs3_18;
/
SET @idx_hs3_19 := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'new_product_apply_detail' AND index_name = 'idx_parent_id'
);
/
SET @sql_idx_hs3_19 := IF(@idx_hs3_19 = 0,
  'ALTER TABLE `new_product_apply_detail` ADD INDEX `idx_parent_id` (`parent_id`)',
  'SELECT 1');
/
PREPARE stmt_idx_hs3_19 FROM @sql_idx_hs3_19;
/
EXECUTE stmt_idx_hs3_19;
/
DEALLOCATE PREPARE stmt_idx_hs3_19;
/
SET @idx_hs3_20 := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'new_product_apply_entry' AND index_name = 'idx_material_id'
);
/
SET @sql_idx_hs3_20 := IF(@idx_hs3_20 = 0,
  'ALTER TABLE `new_product_apply_entry` ADD INDEX `idx_material_id` (`material_id`)',
  'SELECT 1');
/
PREPARE stmt_idx_hs3_20 FROM @sql_idx_hs3_20;
/
EXECUTE stmt_idx_hs3_20;
/
DEALLOCATE PREPARE stmt_idx_hs3_20;
/
SET @idx_hs3_21 := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'new_product_apply_entry' AND index_name = 'idx_parent_id'
);
/
SET @sql_idx_hs3_21 := IF(@idx_hs3_21 = 0,
  'ALTER TABLE `new_product_apply_entry` ADD INDEX `idx_parent_id` (`parent_id`)',
  'SELECT 1');
/
PREPARE stmt_idx_hs3_21 FROM @sql_idx_hs3_21;
/
EXECUTE stmt_idx_hs3_21;
/
DEALLOCATE PREPARE stmt_idx_hs3_21;
/
SET @idx_hs3_22 := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'purchase_order' AND index_name = 'idx_department_id'
);
/
SET @sql_idx_hs3_22 := IF(@idx_hs3_22 = 0,
  'ALTER TABLE `purchase_order` ADD INDEX `idx_department_id` (`department_id`)',
  'SELECT 1');
/
PREPARE stmt_idx_hs3_22 FROM @sql_idx_hs3_22;
/
EXECUTE stmt_idx_hs3_22;
/
DEALLOCATE PREPARE stmt_idx_hs3_22;
/
SET @idx_hs3_23 := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'purchase_order' AND index_name = 'idx_order_date'
);
/
SET @sql_idx_hs3_23 := IF(@idx_hs3_23 = 0,
  'ALTER TABLE `purchase_order` ADD INDEX `idx_order_date` (`order_date`)',
  'SELECT 1');
/
PREPARE stmt_idx_hs3_23 FROM @sql_idx_hs3_23;
/
EXECUTE stmt_idx_hs3_23;
/
DEALLOCATE PREPARE stmt_idx_hs3_23;
/
SET @idx_hs3_24 := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'purchase_order' AND index_name = 'idx_order_status'
);
/
SET @sql_idx_hs3_24 := IF(@idx_hs3_24 = 0,
  'ALTER TABLE `purchase_order` ADD INDEX `idx_order_status` (`order_status`)',
  'SELECT 1');
/
PREPARE stmt_idx_hs3_24 FROM @sql_idx_hs3_24;
/
EXECUTE stmt_idx_hs3_24;
/
DEALLOCATE PREPARE stmt_idx_hs3_24;
/
SET @idx_hs3_25 := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'purchase_order' AND index_name = 'idx_plan_no'
);
/
SET @sql_idx_hs3_25 := IF(@idx_hs3_25 = 0,
  'ALTER TABLE `purchase_order` ADD INDEX `idx_plan_no` (`plan_no`)',
  'SELECT 1');
/
PREPARE stmt_idx_hs3_25 FROM @sql_idx_hs3_25;
/
EXECUTE stmt_idx_hs3_25;
/
DEALLOCATE PREPARE stmt_idx_hs3_25;
/
SET @idx_hs3_26 := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'purchase_order' AND index_name = 'idx_supplier_id'
);
/
SET @sql_idx_hs3_26 := IF(@idx_hs3_26 = 0,
  'ALTER TABLE `purchase_order` ADD INDEX `idx_supplier_id` (`supplier_id`)',
  'SELECT 1');
/
PREPARE stmt_idx_hs3_26 FROM @sql_idx_hs3_26;
/
EXECUTE stmt_idx_hs3_26;
/
DEALLOCATE PREPARE stmt_idx_hs3_26;
/
SET @idx_hs3_27 := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'purchase_order' AND index_name = 'idx_warehouse_id'
);
/
SET @sql_idx_hs3_27 := IF(@idx_hs3_27 = 0,
  'ALTER TABLE `purchase_order` ADD INDEX `idx_warehouse_id` (`warehouse_id`)',
  'SELECT 1');
/
PREPARE stmt_idx_hs3_27 FROM @sql_idx_hs3_27;
/
EXECUTE stmt_idx_hs3_27;
/
DEALLOCATE PREPARE stmt_idx_hs3_27;
/
SET @idx_hs3_28 := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'purchase_order' AND index_name = 'uk_order_no'
);
/
SET @sql_idx_hs3_28 := IF(@idx_hs3_28 = 0,
  'ALTER TABLE `purchase_order` ADD UNIQUE INDEX `uk_order_no` (`order_no`)',
  'SELECT 1');
/
PREPARE stmt_idx_hs3_28 FROM @sql_idx_hs3_28;
/
EXECUTE stmt_idx_hs3_28;
/
DEALLOCATE PREPARE stmt_idx_hs3_28;
/
SET @idx_hs3_29 := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'purchase_order_entry' AND index_name = 'idx_material_code'
);
/
SET @sql_idx_hs3_29 := IF(@idx_hs3_29 = 0,
  'ALTER TABLE `purchase_order_entry` ADD INDEX `idx_material_code` (`material_code`)',
  'SELECT 1');
/
PREPARE stmt_idx_hs3_29 FROM @sql_idx_hs3_29;
/
EXECUTE stmt_idx_hs3_29;
/
DEALLOCATE PREPARE stmt_idx_hs3_29;
/
SET @idx_hs3_30 := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'purchase_order_entry' AND index_name = 'idx_material_id'
);
/
SET @sql_idx_hs3_30 := IF(@idx_hs3_30 = 0,
  'ALTER TABLE `purchase_order_entry` ADD INDEX `idx_material_id` (`material_id`)',
  'SELECT 1');
/
PREPARE stmt_idx_hs3_30 FROM @sql_idx_hs3_30;
/
EXECUTE stmt_idx_hs3_30;
/
DEALLOCATE PREPARE stmt_idx_hs3_30;
/
SET @idx_hs3_31 := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'purchase_order_entry' AND index_name = 'idx_parent_id'
);
/
SET @sql_idx_hs3_31 := IF(@idx_hs3_31 = 0,
  'ALTER TABLE `purchase_order_entry` ADD INDEX `idx_parent_id` (`parent_id`)',
  'SELECT 1');
/
PREPARE stmt_idx_hs3_31 FROM @sql_idx_hs3_31;
/
EXECUTE stmt_idx_hs3_31;
/
DEALLOCATE PREPARE stmt_idx_hs3_31;
/
SET @idx_hs3_32 := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'purchase_plan' AND index_name = 'idx_department_id'
);
/
SET @sql_idx_hs3_32 := IF(@idx_hs3_32 = 0,
  'ALTER TABLE `purchase_plan` ADD INDEX `idx_department_id` (`department_id`)',
  'SELECT 1');
/
PREPARE stmt_idx_hs3_32 FROM @sql_idx_hs3_32;
/
EXECUTE stmt_idx_hs3_32;
/
DEALLOCATE PREPARE stmt_idx_hs3_32;
/
SET @idx_hs3_33 := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'purchase_plan' AND index_name = 'idx_plan_date'
);
/
SET @sql_idx_hs3_33 := IF(@idx_hs3_33 = 0,
  'ALTER TABLE `purchase_plan` ADD INDEX `idx_plan_date` (`plan_date`)',
  'SELECT 1');
/
PREPARE stmt_idx_hs3_33 FROM @sql_idx_hs3_33;
/
EXECUTE stmt_idx_hs3_33;
/
DEALLOCATE PREPARE stmt_idx_hs3_33;
/
SET @idx_hs3_34 := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'purchase_plan' AND index_name = 'idx_plan_status'
);
/
SET @sql_idx_hs3_34 := IF(@idx_hs3_34 = 0,
  'ALTER TABLE `purchase_plan` ADD INDEX `idx_plan_status` (`plan_status`)',
  'SELECT 1');
/
PREPARE stmt_idx_hs3_34 FROM @sql_idx_hs3_34;
/
EXECUTE stmt_idx_hs3_34;
/
DEALLOCATE PREPARE stmt_idx_hs3_34;
/
SET @idx_hs3_35 := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'purchase_plan' AND index_name = 'idx_supplier_id'
);
/
SET @sql_idx_hs3_35 := IF(@idx_hs3_35 = 0,
  'ALTER TABLE `purchase_plan` ADD INDEX `idx_supplier_id` (`supplier_id`)',
  'SELECT 1');
/
PREPARE stmt_idx_hs3_35 FROM @sql_idx_hs3_35;
/
EXECUTE stmt_idx_hs3_35;
/
DEALLOCATE PREPARE stmt_idx_hs3_35;
/
SET @idx_hs3_36 := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'purchase_plan' AND index_name = 'idx_warehouse_id'
);
/
SET @sql_idx_hs3_36 := IF(@idx_hs3_36 = 0,
  'ALTER TABLE `purchase_plan` ADD INDEX `idx_warehouse_id` (`warehouse_id`)',
  'SELECT 1');
/
PREPARE stmt_idx_hs3_36 FROM @sql_idx_hs3_36;
/
EXECUTE stmt_idx_hs3_36;
/
DEALLOCATE PREPARE stmt_idx_hs3_36;
/
SET @idx_hs3_37 := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'purchase_plan' AND index_name = 'uk_plan_no'
);
/
SET @sql_idx_hs3_37 := IF(@idx_hs3_37 = 0,
  'ALTER TABLE `purchase_plan` ADD UNIQUE INDEX `uk_plan_no` (`plan_no`)',
  'SELECT 1');
/
PREPARE stmt_idx_hs3_37 FROM @sql_idx_hs3_37;
/
EXECUTE stmt_idx_hs3_37;
/
DEALLOCATE PREPARE stmt_idx_hs3_37;
/
SET @idx_hs3_38 := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'purchase_plan_entry' AND index_name = 'idx_material_id'
);
/
SET @sql_idx_hs3_38 := IF(@idx_hs3_38 = 0,
  'ALTER TABLE `purchase_plan_entry` ADD INDEX `idx_material_id` (`material_id`)',
  'SELECT 1');
/
PREPARE stmt_idx_hs3_38 FROM @sql_idx_hs3_38;
/
EXECUTE stmt_idx_hs3_38;
/
DEALLOCATE PREPARE stmt_idx_hs3_38;
/
SET @idx_hs3_39 := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'purchase_plan_entry' AND index_name = 'idx_parent_id'
);
/
SET @sql_idx_hs3_39 := IF(@idx_hs3_39 = 0,
  'ALTER TABLE `purchase_plan_entry` ADD INDEX `idx_parent_id` (`parent_id`)',
  'SELECT 1');
/
PREPARE stmt_idx_hs3_39 FROM @sql_idx_hs3_39;
/
EXECUTE stmt_idx_hs3_39;
/
DEALLOCATE PREPARE stmt_idx_hs3_39;
/
SET @idx_hs3_40 := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'stk_batch' AND index_name = 'idx_bill_id'
);
/
SET @sql_idx_hs3_40 := IF(@idx_hs3_40 = 0,
  'ALTER TABLE `stk_batch` ADD INDEX `idx_bill_id` (`bill_id`)',
  'SELECT 1');
/
PREPARE stmt_idx_hs3_40 FROM @sql_idx_hs3_40;
/
EXECUTE stmt_idx_hs3_40;
/
DEALLOCATE PREPARE stmt_idx_hs3_40;
/
SET @idx_hs3_41 := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'stk_batch' AND index_name = 'idx_del_flag'
);
/
SET @sql_idx_hs3_41 := IF(@idx_hs3_41 = 0,
  'ALTER TABLE `stk_batch` ADD INDEX `idx_del_flag` (`del_flag`)',
  'SELECT 1');
/
PREPARE stmt_idx_hs3_41 FROM @sql_idx_hs3_41;
/
EXECUTE stmt_idx_hs3_41;
/
DEALLOCATE PREPARE stmt_idx_hs3_41;
/
SET @idx_hs3_42 := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'stk_batch' AND index_name = 'idx_material_id'
);
/
SET @sql_idx_hs3_42 := IF(@idx_hs3_42 = 0,
  'ALTER TABLE `stk_batch` ADD INDEX `idx_material_id` (`material_id`)',
  'SELECT 1');
/
PREPARE stmt_idx_hs3_42 FROM @sql_idx_hs3_42;
/
EXECUTE stmt_idx_hs3_42;
/
DEALLOCATE PREPARE stmt_idx_hs3_42;
/
SET @idx_hs3_43 := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'stk_batch' AND index_name = 'idx_warehouse_id'
);
/
SET @sql_idx_hs3_43 := IF(@idx_hs3_43 = 0,
  'ALTER TABLE `stk_batch` ADD INDEX `idx_warehouse_id` (`warehouse_id`)',
  'SELECT 1');
/
PREPARE stmt_idx_hs3_43 FROM @sql_idx_hs3_43;
/
EXECUTE stmt_idx_hs3_43;
/
DEALLOCATE PREPARE stmt_idx_hs3_43;
/
SET @idx_hs3_44 := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'stk_batch' AND index_name = 'uk_batch_no'
);
/
SET @sql_idx_hs3_44 := IF(@idx_hs3_44 = 0,
  'ALTER TABLE `stk_batch` ADD UNIQUE INDEX `uk_batch_no` (`batch_no`)',
  'SELECT 1');
/
PREPARE stmt_idx_hs3_44 FROM @sql_idx_hs3_44;
/
EXECUTE stmt_idx_hs3_44;
/
DEALLOCATE PREPARE stmt_idx_hs3_44;
/
SET @idx_hs3_45 := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'stk_inventory' AND index_name = 'idx_batch_id'
);
/
SET @sql_idx_hs3_45 := IF(@idx_hs3_45 = 0,
  'ALTER TABLE `stk_inventory` ADD INDEX `idx_batch_id` (`batch_id`)',
  'SELECT 1');
/
PREPARE stmt_idx_hs3_45 FROM @sql_idx_hs3_45;
/
EXECUTE stmt_idx_hs3_45;
/
DEALLOCATE PREPARE stmt_idx_hs3_45;
/
SET @idx_hs3_46 := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'stk_io_profit_loss' AND index_name = 'idx_bill_status'
);
/
SET @sql_idx_hs3_46 := IF(@idx_hs3_46 = 0,
  'ALTER TABLE `stk_io_profit_loss` ADD INDEX `idx_bill_status` (`bill_status`)',
  'SELECT 1');
/
PREPARE stmt_idx_hs3_46 FROM @sql_idx_hs3_46;
/
EXECUTE stmt_idx_hs3_46;
/
DEALLOCATE PREPARE stmt_idx_hs3_46;
/
SET @idx_hs3_47 := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'stk_io_profit_loss' AND index_name = 'idx_del_flag'
);
/
SET @sql_idx_hs3_47 := IF(@idx_hs3_47 = 0,
  'ALTER TABLE `stk_io_profit_loss` ADD INDEX `idx_del_flag` (`del_flag`)',
  'SELECT 1');
/
PREPARE stmt_idx_hs3_47 FROM @sql_idx_hs3_47;
/
EXECUTE stmt_idx_hs3_47;
/
DEALLOCATE PREPARE stmt_idx_hs3_47;
/
SET @idx_hs3_48 := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'stk_io_profit_loss' AND index_name = 'idx_stocktaking_id'
);
/
SET @sql_idx_hs3_48 := IF(@idx_hs3_48 = 0,
  'ALTER TABLE `stk_io_profit_loss` ADD INDEX `idx_stocktaking_id` (`stocktaking_id`)',
  'SELECT 1');
/
PREPARE stmt_idx_hs3_48 FROM @sql_idx_hs3_48;
/
EXECUTE stmt_idx_hs3_48;
/
DEALLOCATE PREPARE stmt_idx_hs3_48;
/
SET @idx_hs3_49 := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'stk_io_profit_loss' AND index_name = 'idx_warehouse_id'
);
/
SET @sql_idx_hs3_49 := IF(@idx_hs3_49 = 0,
  'ALTER TABLE `stk_io_profit_loss` ADD INDEX `idx_warehouse_id` (`warehouse_id`)',
  'SELECT 1');
/
PREPARE stmt_idx_hs3_49 FROM @sql_idx_hs3_49;
/
EXECUTE stmt_idx_hs3_49;
/
DEALLOCATE PREPARE stmt_idx_hs3_49;
/
SET @idx_hs3_50 := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'stk_io_profit_loss_entry' AND index_name = 'idx_paren_id'
);
/
SET @sql_idx_hs3_50 := IF(@idx_hs3_50 = 0,
  'ALTER TABLE `stk_io_profit_loss_entry` ADD INDEX `idx_paren_id` (`paren_id`)',
  'SELECT 1');
/
PREPARE stmt_idx_hs3_50 FROM @sql_idx_hs3_50;
/
EXECUTE stmt_idx_hs3_50;
/
DEALLOCATE PREPARE stmt_idx_hs3_50;
/
SET @idx_hs3_51 := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'stk_io_profit_loss_entry' AND index_name = 'idx_stocktaking_entry_id'
);
/
SET @sql_idx_hs3_51 := IF(@idx_hs3_51 = 0,
  'ALTER TABLE `stk_io_profit_loss_entry` ADD INDEX `idx_stocktaking_entry_id` (`stocktaking_entry_id`)',
  'SELECT 1');
/
PREPARE stmt_idx_hs3_51 FROM @sql_idx_hs3_51;
/
EXECUTE stmt_idx_hs3_51;
/
DEALLOCATE PREPARE stmt_idx_hs3_51;
/
SET @idx_hs3_52 := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'supp_settlement_bill' AND index_name = 'idx_supp_settlement_invoice'
);
/
SET @sql_idx_hs3_52 := IF(@idx_hs3_52 = 0,
  'ALTER TABLE `supp_settlement_bill` ADD INDEX `idx_supp_settlement_invoice` (`invoice_id`)',
  'SELECT 1');
/
PREPARE stmt_idx_hs3_52 FROM @sql_idx_hs3_52;
/
EXECUTE stmt_idx_hs3_52;
/
DEALLOCATE PREPARE stmt_idx_hs3_52;
/
SET @idx_hs3_53 := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 't_hc_ck_flow' AND index_name = 'idx_bill_id'
);
/
SET @sql_idx_hs3_53 := IF(@idx_hs3_53 = 0,
  'ALTER TABLE `t_hc_ck_flow` ADD INDEX `idx_bill_id` (`bill_id`)',
  'SELECT 1');
/
PREPARE stmt_idx_hs3_53 FROM @sql_idx_hs3_53;
/
EXECUTE stmt_idx_hs3_53;
/
DEALLOCATE PREPARE stmt_idx_hs3_53;
/
SET @idx_hs3_54 := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 't_hc_ck_flow' AND index_name = 'idx_del_flag'
);
/
SET @sql_idx_hs3_54 := IF(@idx_hs3_54 = 0,
  'ALTER TABLE `t_hc_ck_flow` ADD INDEX `idx_del_flag` (`del_flag`)',
  'SELECT 1');
/
PREPARE stmt_idx_hs3_54 FROM @sql_idx_hs3_54;
/
EXECUTE stmt_idx_hs3_54;
/
DEALLOCATE PREPARE stmt_idx_hs3_54;
/
SET @idx_hs3_55 := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 't_hc_ck_flow' AND index_name = 'idx_entry_id'
);
/
SET @sql_idx_hs3_55 := IF(@idx_hs3_55 = 0,
  'ALTER TABLE `t_hc_ck_flow` ADD INDEX `idx_entry_id` (`entry_id`)',
  'SELECT 1');
/
PREPARE stmt_idx_hs3_55 FROM @sql_idx_hs3_55;
/
EXECUTE stmt_idx_hs3_55;
/
DEALLOCATE PREPARE stmt_idx_hs3_55;
/
SET @idx_hs3_56 := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 't_hc_ck_flow' AND index_name = 'idx_flow_time'
);
/
SET @sql_idx_hs3_56 := IF(@idx_hs3_56 = 0,
  'ALTER TABLE `t_hc_ck_flow` ADD INDEX `idx_flow_time` (`flow_time`)',
  'SELECT 1');
/
PREPARE stmt_idx_hs3_56 FROM @sql_idx_hs3_56;
/
EXECUTE stmt_idx_hs3_56;
/
DEALLOCATE PREPARE stmt_idx_hs3_56;
/
SET @idx_hs3_57 := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 't_hc_ks_flow' AND index_name = 'idx_bill_id'
);
/
SET @sql_idx_hs3_57 := IF(@idx_hs3_57 = 0,
  'ALTER TABLE `t_hc_ks_flow` ADD INDEX `idx_bill_id` (`bill_id`)',
  'SELECT 1');
/
PREPARE stmt_idx_hs3_57 FROM @sql_idx_hs3_57;
/
EXECUTE stmt_idx_hs3_57;
/
DEALLOCATE PREPARE stmt_idx_hs3_57;
/
SET @idx_hs3_58 := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 't_hc_ks_flow' AND index_name = 'idx_del_flag'
);
/
SET @sql_idx_hs3_58 := IF(@idx_hs3_58 = 0,
  'ALTER TABLE `t_hc_ks_flow` ADD INDEX `idx_del_flag` (`del_flag`)',
  'SELECT 1');
/
PREPARE stmt_idx_hs3_58 FROM @sql_idx_hs3_58;
/
EXECUTE stmt_idx_hs3_58;
/
DEALLOCATE PREPARE stmt_idx_hs3_58;
/
SET @idx_hs3_59 := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 't_hc_ks_flow' AND index_name = 'idx_entry_id'
);
/
SET @sql_idx_hs3_59 := IF(@idx_hs3_59 = 0,
  'ALTER TABLE `t_hc_ks_flow` ADD INDEX `idx_entry_id` (`entry_id`)',
  'SELECT 1');
/
PREPARE stmt_idx_hs3_59 FROM @sql_idx_hs3_59;
/
EXECUTE stmt_idx_hs3_59;
/
DEALLOCATE PREPARE stmt_idx_hs3_59;
/
SET @idx_hs3_60 := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 't_hc_ks_flow' AND index_name = 'idx_flow_time'
);
/
SET @sql_idx_hs3_60 := IF(@idx_hs3_60 = 0,
  'ALTER TABLE `t_hc_ks_flow` ADD INDEX `idx_flow_time` (`flow_time`)',
  'SELECT 1');
/
PREPARE stmt_idx_hs3_60 FROM @sql_idx_hs3_60;
/
EXECUTE stmt_idx_hs3_60;
/
DEALLOCATE PREPARE stmt_idx_hs3_60;
/
SET @idx_hs3_61 := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 't_hc_ks_xh' AND index_name = 'idx_consume_bill_date'
);
/
SET @sql_idx_hs3_61 := IF(@idx_hs3_61 = 0,
  'ALTER TABLE `t_hc_ks_xh` ADD INDEX `idx_consume_bill_date` (`consume_bill_date`)',
  'SELECT 1');
/
PREPARE stmt_idx_hs3_61 FROM @sql_idx_hs3_61;
/
EXECUTE stmt_idx_hs3_61;
/
DEALLOCATE PREPARE stmt_idx_hs3_61;
/
SET @idx_hs3_62 := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 't_hc_ks_xh' AND index_name = 'idx_consume_bill_no'
);
/
SET @sql_idx_hs3_62 := IF(@idx_hs3_62 = 0,
  'ALTER TABLE `t_hc_ks_xh` ADD INDEX `idx_consume_bill_no` (`consume_bill_no`)',
  'SELECT 1');
/
PREPARE stmt_idx_hs3_62 FROM @sql_idx_hs3_62;
/
EXECUTE stmt_idx_hs3_62;
/
DEALLOCATE PREPARE stmt_idx_hs3_62;
/
SET @idx_hs3_63 := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 't_hc_ks_xh' AND index_name = 'idx_consume_bill_status'
);
/
SET @sql_idx_hs3_63 := IF(@idx_hs3_63 = 0,
  'ALTER TABLE `t_hc_ks_xh` ADD INDEX `idx_consume_bill_status` (`consume_bill_status`)',
  'SELECT 1');
/
PREPARE stmt_idx_hs3_63 FROM @sql_idx_hs3_63;
/
EXECUTE stmt_idx_hs3_63;
/
DEALLOCATE PREPARE stmt_idx_hs3_63;
/
SET @idx_hs3_64 := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 't_hc_ks_xh' AND index_name = 'idx_del_flag'
);
/
SET @sql_idx_hs3_64 := IF(@idx_hs3_64 = 0,
  'ALTER TABLE `t_hc_ks_xh` ADD INDEX `idx_del_flag` (`del_flag`)',
  'SELECT 1');
/
PREPARE stmt_idx_hs3_64 FROM @sql_idx_hs3_64;
/
EXECUTE stmt_idx_hs3_64;
/
DEALLOCATE PREPARE stmt_idx_hs3_64;
/
SET @idx_hs3_65 := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 't_hc_ks_xh' AND index_name = 'idx_department_id'
);
/
SET @sql_idx_hs3_65 := IF(@idx_hs3_65 = 0,
  'ALTER TABLE `t_hc_ks_xh` ADD INDEX `idx_department_id` (`department_id`)',
  'SELECT 1');
/
PREPARE stmt_idx_hs3_65 FROM @sql_idx_hs3_65;
/
EXECUTE stmt_idx_hs3_65;
/
DEALLOCATE PREPARE stmt_idx_hs3_65;
/
SET @idx_hs3_66 := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 't_hc_ks_xh' AND index_name = 'idx_warehouse_id'
);
/
SET @sql_idx_hs3_66 := IF(@idx_hs3_66 = 0,
  'ALTER TABLE `t_hc_ks_xh` ADD INDEX `idx_warehouse_id` (`warehouse_id`)',
  'SELECT 1');
/
PREPARE stmt_idx_hs3_66 FROM @sql_idx_hs3_66;
/
EXECUTE stmt_idx_hs3_66;
/
DEALLOCATE PREPARE stmt_idx_hs3_66;
/
SET @idx_hs3_67 := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 't_hc_ks_xh_entry' AND index_name = 'idx_del_flag'
);
/
SET @sql_idx_hs3_67 := IF(@idx_hs3_67 = 0,
  'ALTER TABLE `t_hc_ks_xh_entry` ADD INDEX `idx_del_flag` (`del_flag`)',
  'SELECT 1');
/
PREPARE stmt_idx_hs3_67 FROM @sql_idx_hs3_67;
/
EXECUTE stmt_idx_hs3_67;
/
DEALLOCATE PREPARE stmt_idx_hs3_67;
/
SET @idx_hs3_68 := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 't_hc_ks_xh_entry' AND index_name = 'idx_material_id'
);
/
SET @sql_idx_hs3_68 := IF(@idx_hs3_68 = 0,
  'ALTER TABLE `t_hc_ks_xh_entry` ADD INDEX `idx_material_id` (`material_id`)',
  'SELECT 1');
/
PREPARE stmt_idx_hs3_68 FROM @sql_idx_hs3_68;
/
EXECUTE stmt_idx_hs3_68;
/
DEALLOCATE PREPARE stmt_idx_hs3_68;
/
SET @idx_hs3_69 := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 't_hc_ks_xh_entry' AND index_name = 'idx_paren_id'
);
/
SET @sql_idx_hs3_69 := IF(@idx_hs3_69 = 0,
  'ALTER TABLE `t_hc_ks_xh_entry` ADD INDEX `idx_paren_id` (`paren_id`)',
  'SELECT 1');
/
PREPARE stmt_idx_hs3_69 FROM @sql_idx_hs3_69;
/
EXECUTE stmt_idx_hs3_69;
/
DEALLOCATE PREPARE stmt_idx_hs3_69;
/

-- ========== is_deleted backfill (tables missing del_flag/is_deleted) ==========
-- Rule: if table has neither del_flag nor is_deleted, add is_deleted (convention §3).
CALL add_table_column('fd_department_change_log', 'is_deleted', 'tinyint NOT NULL', 'soft delete 0 normal 1 deleted', '0');
/
CALL add_table_column('fd_supplier_change_log', 'is_deleted', 'tinyint NOT NULL', 'soft delete 0 normal 1 deleted', '0');
/
CALL add_table_column('fd_factory_change_log', 'is_deleted', 'tinyint NOT NULL', 'soft delete 0 normal 1 deleted', '0');
/
CALL add_table_column('fd_material_import', 'is_deleted', 'tinyint NOT NULL', 'soft delete 0 normal 1 deleted', '0');
/
CALL add_table_column('bas_apply_template_entry', 'is_deleted', 'tinyint NOT NULL', 'soft delete 0 normal 1 deleted', '0');
/
CALL add_table_column('fd_material_status_log', 'is_deleted', 'tinyint NOT NULL', 'soft delete 0 normal 1 deleted', '0');
/
CALL add_table_column('fd_material_change_log', 'is_deleted', 'tinyint NOT NULL', 'soft delete 0 normal 1 deleted', '0');
/
CALL add_table_column('fd_material_his_charge_bind', 'is_deleted', 'tinyint NOT NULL', 'soft delete 0 normal 1 deleted', '0');
/
CALL add_table_column('sys_user_department', 'is_deleted', 'tinyint NOT NULL', 'soft delete 0 normal 1 deleted', '0');
/
CALL add_table_column('sys_user_post', 'is_deleted', 'tinyint NOT NULL', 'soft delete 0 normal 1 deleted', '0');
/
CALL add_table_column('hc_user_permission_menu', 'is_deleted', 'tinyint NOT NULL', 'soft delete 0 normal 1 deleted', '0');
/
CALL add_table_column('hc_customer_menu', 'is_deleted', 'tinyint NOT NULL', 'soft delete 0 normal 1 deleted', '0');
/
CALL add_table_column('hc_customer_menu_status_log', 'is_deleted', 'tinyint NOT NULL', 'soft delete 0 normal 1 deleted', '0');
/
CALL add_table_column('hc_customer_menu_period_log', 'is_deleted', 'tinyint NOT NULL', 'soft delete 0 normal 1 deleted', '0');
/
CALL add_table_column('hc_customer_status_log', 'is_deleted', 'tinyint NOT NULL', 'soft delete 0 normal 1 deleted', '0');
/
CALL add_table_column('hc_customer_period_log', 'is_deleted', 'tinyint NOT NULL', 'soft delete 0 normal 1 deleted', '0');
/
CALL add_table_column('supp_settlement_invoice', 'is_deleted', 'tinyint NOT NULL', 'soft delete 0 normal 1 deleted', '0');
/
CALL add_table_column('stk_delivery_line_cap', 'is_deleted', 'tinyint NOT NULL', 'soft delete 0 normal 1 deleted', '0');
/
CALL add_table_column('t_hc_ks_xh_entry_ref', 'is_deleted', 'tinyint NOT NULL', 'soft delete 0 normal 1 deleted', '0');
/
CALL add_table_column('sys_print_setting', 'is_deleted', 'tinyint NOT NULL', 'soft delete 0 normal 1 deleted', '0');
/
CALL add_table_column('sys_license', 'is_deleted', 'tinyint NOT NULL', 'soft delete 0 normal 1 deleted', '0');
/
CALL add_table_column('gz_order_entry_code_ref', 'is_deleted', 'tinyint NOT NULL', 'soft delete 0 normal 1 deleted', '0');
/
CALL add_table_column('gz_shipment_entry_ref', 'is_deleted', 'tinyint NOT NULL', 'soft delete 0 normal 1 deleted', '0');
/
CALL add_table_column('gz_refund_goods_entry_ref', 'is_deleted', 'tinyint NOT NULL', 'soft delete 0 normal 1 deleted', '0');
/
CALL add_table_column('sys_data_backup_config', 'is_deleted', 'tinyint NOT NULL', 'soft delete 0 normal 1 deleted', '0');
/
CALL add_table_column('sys_his_external_db', 'is_deleted', 'tinyint NOT NULL', 'soft delete 0 normal 1 deleted', '0');
/
CALL add_table_column('his_inpatient_charge_mirror', 'is_deleted', 'tinyint NOT NULL', 'soft delete 0 normal 1 deleted', '0');
/
CALL add_table_column('his_outpatient_charge_mirror', 'is_deleted', 'tinyint NOT NULL', 'soft delete 0 normal 1 deleted', '0');
/
CALL add_table_column('his_patient_charge_mirror_unified', 'is_deleted', 'tinyint NOT NULL', 'soft delete 0 normal 1 deleted', '0');
/
CALL add_table_column('his_charge_fetch_batch', 'is_deleted', 'tinyint NOT NULL', 'soft delete 0 normal 1 deleted', '0');
/
CALL add_table_column('his_charge_item_mirror', 'is_deleted', 'tinyint NOT NULL', 'soft delete 0 normal 1 deleted', '0');
/
CALL add_table_column('his_mirror_process_log', 'is_deleted', 'tinyint NOT NULL', 'soft delete 0 normal 1 deleted', '0');
/
CALL add_table_column('sys_print_doc_rows', 'is_deleted', 'tinyint NOT NULL', 'soft delete 0 normal 1 deleted', '0');
/
CALL add_table_column('gz_bill_entry_change_log', 'is_deleted', 'tinyint NOT NULL', 'soft delete 0 normal 1 deleted', '0');
/
CALL add_table_column('stk_bill_entry_change_log', 'is_deleted', 'tinyint NOT NULL', 'soft delete 0 normal 1 deleted', '0');
/
CALL add_table_column('spd_foundation_data_snapshot', 'is_deleted', 'tinyint NOT NULL', 'soft delete 0 normal 1 deleted', '0');
/
CALL add_table_column('sys_user_home_pref', 'is_deleted', 'tinyint NOT NULL', 'soft delete 0 normal 1 deleted', '0');
/
CALL add_table_column('sys_user_menu_hit', 'is_deleted', 'tinyint NOT NULL', 'soft delete 0 normal 1 deleted', '0');
/
CALL add_table_column('fd_warehouse_change_log', 'is_deleted', 'tinyint NOT NULL', 'soft delete 0 normal 1 deleted', '0');
/
CALL add_table_column('fd_unit_change_log', 'is_deleted', 'tinyint NOT NULL', 'soft delete 0 normal 1 deleted', '0');
/
CALL add_table_column('fd_finance_category_change_log', 'is_deleted', 'tinyint NOT NULL', 'soft delete 0 normal 1 deleted', '0');
/
CALL add_table_column('fd_warehouse_category_change_log', 'is_deleted', 'tinyint NOT NULL', 'soft delete 0 normal 1 deleted', '0');
/
CALL add_table_column('fd_location_change_log', 'is_deleted', 'tinyint NOT NULL', 'soft delete 0 normal 1 deleted', '0');
/

-- ========== audit name snapshots + business delete_by/time ==========
-- operator user_name snapshots (idempotent add_table_column)
CALL add_table_column('bas_apply', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('bas_apply', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('bas_apply', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('bas_apply', 'audit_by_name', 'varchar(64)', 'auditor user_name snapshot', NULL);
/
CALL add_table_column('bas_apply_entry', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('bas_apply_entry', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('bas_apply_entry', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('bas_apply_template', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('bas_apply_template', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('bas_apply_template', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('bas_apply_template_entry', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('bas_apply_template_entry', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('bas_apply_template_entry', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('biz_invoice', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('biz_invoice', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('biz_invoice', 'audit_by_name', 'varchar(64)', 'auditor user_name snapshot', NULL);
/
CALL add_table_column('dep_inventory_warning', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('dep_inventory_warning', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('dep_inventory_warning', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('dep_pur_apply_ck_entry_ref', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('dep_pur_apply_ck_entry_ref', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('dep_purchase_apply', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('dep_purchase_apply', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('dep_purchase_apply', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('dep_purchase_apply', 'audit_by_name', 'varchar(64)', 'auditor user_name snapshot', NULL);
/
CALL add_table_column('dep_purchase_apply_agg', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('dep_purchase_apply_agg', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('dep_purchase_apply_agg', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('dep_purchase_apply_agg', 'audit_by_name', 'varchar(64)', 'auditor user_name snapshot', NULL);
/
CALL add_table_column('dep_purchase_apply_agg_entry', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('dep_purchase_apply_agg_entry', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('dep_purchase_apply_agg_entry', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('dep_purchase_apply_entry', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('dep_purchase_apply_entry', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('dep_purchase_apply_entry', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('dept_fixed_number', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('dept_fixed_number', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('dept_fixed_number', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('fd_department', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('fd_department', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('fd_department_change_log', 'operator_name', 'varchar(64)', 'operator user_name snapshot', NULL);
/
CALL add_table_column('fd_factory', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('fd_factory', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('fd_factory', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('fd_factory_change_log', 'operator_name', 'varchar(64)', 'operator user_name snapshot', NULL);
/
CALL add_table_column('fd_finance_category', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('fd_finance_category', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('fd_finance_category', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('fd_finance_category_change_log', 'operator_name', 'varchar(64)', 'operator user_name snapshot', NULL);
/
CALL add_table_column('fd_focus18', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('fd_focus18', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('fd_focus18', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('fd_jc_period', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('fd_jc_period', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('fd_jc_period', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('fd_jc_report', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('fd_jc_report', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('fd_jc_report', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('fd_jc_type', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('fd_jc_type', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('fd_jc_type', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('fd_location', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('fd_location', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('fd_location', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('fd_location_change_log', 'operator_name', 'varchar(64)', 'operator user_name snapshot', NULL);
/
CALL add_table_column('fd_material', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('fd_material', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('fd_material', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('fd_material_category', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('fd_material_category', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('fd_material_category', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('fd_material_change_log', 'operator_name', 'varchar(64)', 'operator user_name snapshot', NULL);
/
CALL add_table_column('fd_material_import', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('fd_material_import', 'operator_name', 'varchar(64)', 'operator user_name snapshot', NULL);
/
CALL add_table_column('fd_material_status_log', 'operator_name', 'varchar(64)', 'operator user_name snapshot', NULL);
/
CALL add_table_column('fd_supplier', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('fd_supplier', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('fd_supplier', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('fd_supplier_change_log', 'operator_name', 'varchar(64)', 'operator user_name snapshot', NULL);
/
CALL add_table_column('fd_unit', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('fd_unit', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('fd_unit', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('fd_unit_change_log', 'operator_name', 'varchar(64)', 'operator user_name snapshot', NULL);
/
CALL add_table_column('fd_warehouse', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('fd_warehouse', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('fd_warehouse_category', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('fd_warehouse_category', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('fd_warehouse_category', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('fd_warehouse_category_change_log', 'operator_name', 'varchar(64)', 'operator user_name snapshot', NULL);
/
CALL add_table_column('fd_warehouse_change_log', 'operator_name', 'varchar(64)', 'operator user_name snapshot', NULL);
/
CALL add_table_column('fin_invoice', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('fin_invoice', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('fin_invoice', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('fin_invoice', 'audit_by_name', 'varchar(64)', 'auditor user_name snapshot', NULL);
/
CALL add_table_column('gen_table', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('gen_table', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('gen_table_column', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('gen_table_column', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('gz_bill_entry_change_log', 'operator_name', 'varchar(64)', 'operator user_name snapshot', NULL);
/
CALL add_table_column('gz_dep_apply', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('gz_dep_apply', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('gz_dep_apply', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('gz_dep_apply_entry', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('gz_dep_apply_entry', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('gz_dep_apply_entry', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('gz_dep_flow', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('gz_dep_flow', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('gz_dep_flow', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('gz_dep_inventory', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('gz_dep_inventory', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('gz_dep_inventory', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('gz_depot_inventory', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('gz_depot_inventory', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('gz_depot_inventory', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('gz_high_consume_confirm', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('gz_high_consume_confirm', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('gz_high_consume_confirm', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('gz_high_consume_confirm_bill', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('gz_high_consume_confirm_line', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('gz_order', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('gz_order', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('gz_order', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('gz_order', 'audit_by_name', 'varchar(64)', 'auditor user_name snapshot', NULL);
/
CALL add_table_column('gz_order_entry', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('gz_order_entry', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('gz_order_entry', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('gz_order_entry_code_ref', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('gz_order_entry_inhospitalcode_list', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('gz_order_entry_inhospitalcode_list', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('gz_order_entry_inhospitalcode_list', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('gz_order_entry_inhospitalcode_list_ref', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('gz_order_entry_inhospitalcode_list_ref', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('gz_order_entry_inhospitalcode_list_ref', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('gz_patient_info', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('gz_patient_info', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('gz_patient_info', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('gz_refund_goods', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('gz_refund_goods', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('gz_refund_goods', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('gz_refund_goods', 'audit_by_name', 'varchar(64)', 'auditor user_name snapshot', NULL);
/
CALL add_table_column('gz_refund_goods_entry', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('gz_refund_goods_entry', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('gz_refund_goods_entry', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('gz_refund_goods_entry_ref', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('gz_refund_stock', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('gz_refund_stock', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('gz_refund_stock', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('gz_refund_stock', 'audit_by_name', 'varchar(64)', 'auditor user_name snapshot', NULL);
/
CALL add_table_column('gz_refund_stock_entry', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('gz_refund_stock_entry', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('gz_refund_stock_entry', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('gz_shipment', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('gz_shipment', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('gz_shipment', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('gz_shipment', 'audit_by_name', 'varchar(64)', 'auditor user_name snapshot', NULL);
/
CALL add_table_column('gz_shipment_entry', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('gz_shipment_entry', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('gz_shipment_entry', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('gz_shipment_entry_ref', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('gz_traceability', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('gz_traceability', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('gz_traceability', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('gz_traceability', 'audit_by_name', 'varchar(64)', 'auditor user_name snapshot', NULL);
/
CALL add_table_column('gz_traceability_entry', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('gz_traceability_entry', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('gz_traceability_entry', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('gz_wh_flow', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('gz_wh_flow', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('gz_wh_flow', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('hc_barcode_flow', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('hc_barcode_flow', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('hc_barcode_flow', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('hc_barcode_master', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('hc_barcode_master', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('hc_barcode_master', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('hc_customer_menu', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('hc_customer_menu', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('hc_customer_menu_period_log', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('hc_customer_period_log', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('hc_doc_bill_ref', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('hc_doc_bill_ref', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('hc_doc_bill_ref', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('hc_user_permission_menu', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('his_billing_refund_order', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('his_billing_refund_order', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('his_billing_refund_order', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('his_billing_refund_order_line', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('his_billing_refund_order_line', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('his_billing_refund_order_line', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('his_charge_fetch_batch', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('his_charge_fetch_batch', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('his_charge_item_mirror', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('his_hc_info', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('his_hc_info', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('his_hc_info', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('his_inpatient_charge_mirror', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('his_inpatient_charge_mirror', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('his_inpatient_charge_mirror', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('his_mirror_consume_link', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('his_mirror_consume_link', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('his_outpatient_charge_mirror', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('his_outpatient_charge_mirror', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('his_outpatient_charge_mirror', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('his_patient_charge_mirror_unified', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('his_patient_charge_mirror_unified', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('his_patient_charge_mirror_unified', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('new_product_apply', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('new_product_apply', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('new_product_apply', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('new_product_apply_detail', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('new_product_apply_detail', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('new_product_apply_detail', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('new_product_apply_entry', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('new_product_apply_entry', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('new_product_apply_entry', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('purchase_forecast_entry', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('purchase_forecast_entry', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('purchase_forecast_entry', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('purchase_forecast_task', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('purchase_forecast_task', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('purchase_forecast_task', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('purchase_order', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('purchase_order', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('purchase_order', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('purchase_order', 'audit_by_name', 'varchar(64)', 'auditor user_name snapshot', NULL);
/
CALL add_table_column('purchase_order_entry', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('purchase_order_entry', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('purchase_order_entry', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('purchase_plan', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('purchase_plan', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('purchase_plan', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('purchase_plan', 'audit_by_name', 'varchar(64)', 'auditor user_name snapshot', NULL);
/
CALL add_table_column('purchase_plan_entry', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('purchase_plan_entry', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('purchase_plan_entry', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('purchase_plan_entry_apply', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('purchase_plan_entry_apply', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('purchase_plan_entry_apply', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('purchase_plan_entry_dep_apply', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('purchase_plan_entry_dep_apply', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('purchase_plan_entry_dep_apply', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('purchase_price_adjust', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('purchase_price_adjust', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('purchase_price_adjust', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('purchase_price_adjust', 'audit_by_name', 'varchar(64)', 'auditor user_name snapshot', NULL);
/
CALL add_table_column('purchase_price_adjust_entry', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('purchase_price_adjust_entry', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('purchase_price_adjust_entry', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('scm_certificate_config', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('scm_certificate_config', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('scm_certificate_type', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('scm_certificate_type', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('scm_delivery', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('scm_delivery', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('scm_delivery', 'audit_by_name', 'varchar(64)', 'auditor user_name snapshot', NULL);
/
CALL add_table_column('scm_delivery_detail', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('scm_delivery_detail', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('scm_delivery_invoice', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('scm_delivery_invoice', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('scm_hospital', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('scm_hospital', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('scm_hospital_menu_auth', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('scm_hospital_supplier', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('scm_hospital_supplier', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('scm_hospital_supplier', 'audit_by_name', 'varchar(64)', 'auditor user_name snapshot', NULL);
/
CALL add_table_column('scm_hospital_supplier_apply', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('scm_hospital_supplier_apply', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('scm_hospital_supplier_apply', 'audit_by_name', 'varchar(64)', 'auditor user_name snapshot', NULL);
/
CALL add_table_column('scm_hospital_supplier_permission', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('scm_hospital_supplier_permission', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('scm_hospital_user', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('scm_hospital_user', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('scm_manufacturer', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('scm_manufacturer', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('scm_material_category', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('scm_material_category', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('scm_material_dict', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('scm_material_dict', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('scm_notice_receiver', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('scm_order', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('scm_order', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('scm_order_detail', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('scm_order_detail', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('scm_order_detail_delivery_rel', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('scm_product_cert_license_snap', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('scm_product_cert_license_snap', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('scm_product_certificate', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('scm_product_certificate', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('scm_product_certificate', 'audit_by_name', 'varchar(64)', 'auditor user_name snapshot', NULL);
/
CALL add_table_column('scm_product_certificate_aux', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('scm_product_certificate_aux', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('scm_purchase_statistics', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('scm_purchase_statistics', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('scm_settlement', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('scm_settlement', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('scm_settlement', 'audit_by_name', 'varchar(64)', 'auditor user_name snapshot', NULL);
/
CALL add_table_column('scm_settlement_detail', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('scm_settlement_detail', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('scm_spd_supplier_bind', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('scm_spd_supplier_bind', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('scm_spd_tenant_bind', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('scm_spd_tenant_bind', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('scm_supplier', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('scm_supplier', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('scm_supplier', 'audit_by_name', 'varchar(64)', 'auditor user_name snapshot', NULL);
/
CALL add_table_column('scm_supplier_cert_change_log', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('scm_supplier_certificate', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('scm_supplier_certificate', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('scm_supplier_certificate', 'audit_by_name', 'varchar(64)', 'auditor user_name snapshot', NULL);
/
CALL add_table_column('scm_supplier_code_mapping', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('scm_supplier_code_mapping', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('scm_supplier_export_log', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('scm_supplier_menu_auth', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('scm_supplier_user', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('scm_supplier_user', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('scm_supplier_user_apply', 'audit_by_name', 'varchar(64)', 'auditor user_name snapshot', NULL);
/
CALL add_table_column('scm_tenant', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('scm_tenant', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('scm_tenant_menu', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('scm_tenant_menu_pause', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('scm_tenant_menu_pause', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('scm_tenant_status_period', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('scm_tenant_status_period', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('spd_foundation_data_snapshot', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('spd_foundation_data_snapshot', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('spd_scm_material_apply_log', 'apply_by_name', 'varchar(64)', 'applicant user_name snapshot', NULL);
/
CALL add_table_column('spd_scm_material_archive', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('spd_scm_material_archive', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('spd_scm_material_push_field_cfg', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('spd_scm_material_push_field_cfg', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('spd_scm_supplier_bind', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('spd_scm_supplier_bind', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('spd_scm_tenant_bind', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('spd_scm_tenant_bind', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('stk_batch', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('stk_batch', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('stk_batch', 'audit_by_name', 'varchar(64)', 'auditor user_name snapshot', NULL);
/
CALL add_table_column('stk_bill_entry_change_log', 'operator_name', 'varchar(64)', 'operator user_name snapshot', NULL);
/
CALL add_table_column('stk_delivery_line_cap', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('stk_dep_inventory', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('stk_dep_inventory', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('stk_dep_inventory', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('stk_initial_import', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('stk_initial_import', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('stk_initial_import', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('stk_initial_import', 'audit_by_name', 'varchar(64)', 'auditor user_name snapshot', NULL);
/
CALL add_table_column('stk_initial_import_entry', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('stk_inventory', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('stk_inventory', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('stk_inventory', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('stk_io_bill', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('stk_io_bill', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('stk_io_bill', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('stk_io_bill', 'audit_by_name', 'varchar(64)', 'auditor user_name snapshot', NULL);
/
CALL add_table_column('stk_io_bill_entry', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('stk_io_bill_entry', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('stk_io_bill_entry', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('stk_io_profit_loss', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('stk_io_profit_loss', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('stk_io_profit_loss', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('stk_io_profit_loss', 'audit_by_name', 'varchar(64)', 'auditor user_name snapshot', NULL);
/
CALL add_table_column('stk_io_profit_loss_entry', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('stk_io_profit_loss_entry', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('stk_io_profit_loss_entry', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('stk_io_stocktaking', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('stk_io_stocktaking', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('stk_io_stocktaking', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('stk_io_stocktaking_entry', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('stk_io_stocktaking_entry', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('stk_io_stocktaking_entry', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('stk_lv_io_inhospital_barcode', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('stk_lv_io_inhospital_barcode', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('stk_lv_io_inhospital_barcode', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('stk_lv_io_inhospital_barcode', 'audit_by_name', 'varchar(64)', 'auditor user_name snapshot', NULL);
/
CALL add_table_column('stk_profit_loss_pending', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('stk_profit_loss_pending', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('stk_profit_loss_pending', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('stk_scrap_bill', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('stk_scrap_bill', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('stk_scrap_bill', 'audit_by_name', 'varchar(64)', 'auditor user_name snapshot', NULL);
/
CALL add_table_column('stk_scrap_bill_entry', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('stk_scrap_bill_entry', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('supp_settlement_bill', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('supp_settlement_bill', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('supp_settlement_bill', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('supp_settlement_bill', 'audit_by_name', 'varchar(64)', 'auditor user_name snapshot', NULL);
/
CALL add_table_column('supp_settlement_bill_entry', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('supp_settlement_invoice', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('sys_config', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('sys_config', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('sys_data_backup_config', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('sys_data_backup_config', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('sys_data_backup_config', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('sys_dept', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('sys_dept', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('sys_dept', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('sys_dict_data', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('sys_dict_data', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('sys_dict_type', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('sys_dict_type', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('sys_his_external_db', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('sys_job', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('sys_job', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('sys_license', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('sys_license', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('sys_license', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('sys_menu', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('sys_menu', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('sys_notice', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('sys_notice', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('sys_post', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('sys_post', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('sys_post', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('sys_print_doc_rows', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('sys_print_doc_rows', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('sys_print_doc_rows', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('sys_print_setting', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('sys_print_setting', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('sys_print_setting', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('sys_role', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('sys_role', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('sys_sheet_id', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('sys_sheet_id', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('sys_sheet_id', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('sys_user', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('sys_user', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('sys_user_department', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('sys_user_menu', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('sys_user_role', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('sys_user_warehouse', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('t_hc_ck_flow', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('t_hc_ck_flow', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('t_hc_ck_flow', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('t_hc_ks_flow', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('t_hc_ks_flow', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('t_hc_ks_flow', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('t_hc_ks_xh', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('t_hc_ks_xh', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('t_hc_ks_xh', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('t_hc_ks_xh', 'audit_by_name', 'varchar(64)', 'auditor user_name snapshot', NULL);
/
CALL add_table_column('t_hc_ks_xh_entry', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('t_hc_ks_xh_entry', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('t_hc_ks_xh_entry', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('t_hc_ks_xh_entry_ref', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('wh_fixed_number', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('wh_fixed_number', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('wh_fixed_number', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('wh_settlement_bill', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('wh_settlement_bill', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('wh_settlement_bill', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('wh_settlement_bill', 'audit_by_name', 'varchar(64)', 'auditor user_name snapshot', NULL);
/
CALL add_table_column('wh_settlement_bill_entry', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('wh_warehouse_apply', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('wh_warehouse_apply', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('wh_warehouse_apply', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('wh_warehouse_apply_entry', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('wh_warehouse_apply_entry', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('wh_warehouse_apply_entry', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('wh_wh_apply_ck_entry_ref', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('wh_wh_apply_ck_entry_ref', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('zs_tp_order', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('zs_tp_order', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('zs_tp_order_detail_delivery_rel', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/

-- ========== business soft-delete delete_by/time (restored) ==========
CALL add_table_column('fd_material_import', 'delete_by', 'varchar(64)', 'deleter user_id', NULL);
/
CALL add_table_column('fd_material_import', 'delete_time', 'datetime', 'delete time', NULL);
/
CALL add_table_column('hc_customer_menu', 'delete_by', 'varchar(64)', 'deleter user_id', NULL);
/
CALL add_table_column('hc_customer_menu', 'delete_time', 'datetime', 'delete time', NULL);
/
CALL add_table_column('stk_delivery_line_cap', 'delete_by', 'varchar(64)', 'deleter user_id', NULL);
/
CALL add_table_column('stk_delivery_line_cap', 'delete_time', 'datetime', 'delete time', NULL);
/
CALL add_table_column('sys_print_setting', 'delete_by', 'varchar(64)', 'deleter user_id', NULL);
/
CALL add_table_column('sys_print_setting', 'delete_time', 'datetime', 'delete time', NULL);
/
CALL add_table_column('sys_license', 'delete_by', 'varchar(64)', 'deleter user_id', NULL);
/
CALL add_table_column('sys_license', 'delete_time', 'datetime', 'delete time', NULL);
/
CALL add_table_column('sys_data_backup_config', 'delete_by', 'varchar(64)', 'deleter user_id', NULL);
/
CALL add_table_column('sys_data_backup_config', 'delete_time', 'datetime', 'delete time', NULL);
/
CALL add_table_column('sys_his_external_db', 'delete_by', 'varchar(64)', 'deleter user_id', NULL);
/
CALL add_table_column('sys_his_external_db', 'delete_time', 'datetime', 'delete time', NULL);
/
CALL add_table_column('his_inpatient_charge_mirror', 'delete_by', 'varchar(64)', 'deleter user_id', NULL);
/
CALL add_table_column('his_inpatient_charge_mirror', 'delete_time', 'datetime', 'delete time', NULL);
/
CALL add_table_column('his_outpatient_charge_mirror', 'delete_by', 'varchar(64)', 'deleter user_id', NULL);
/
CALL add_table_column('his_outpatient_charge_mirror', 'delete_time', 'datetime', 'delete time', NULL);
/
CALL add_table_column('his_patient_charge_mirror_unified', 'delete_by', 'varchar(64)', 'deleter user_id', NULL);
/
CALL add_table_column('his_patient_charge_mirror_unified', 'delete_time', 'datetime', 'delete time', NULL);
/
CALL add_table_column('his_charge_fetch_batch', 'delete_by', 'varchar(64)', 'deleter user_id', NULL);
/
CALL add_table_column('his_charge_fetch_batch', 'delete_time', 'datetime', 'delete time', NULL);
/
CALL add_table_column('his_charge_item_mirror', 'delete_by', 'varchar(64)', 'deleter user_id', NULL);
/
CALL add_table_column('his_charge_item_mirror', 'delete_time', 'datetime', 'delete time', NULL);
/
CALL add_table_column('gz_high_consume_confirm', 'delete_by', 'varchar(64)', 'deleter user_id', NULL);
/
CALL add_table_column('gz_high_consume_confirm', 'delete_time', 'datetime', 'delete time', NULL);
/
CALL add_table_column('gz_high_consume_confirm_line', 'delete_by', 'varchar(64)', 'deleter user_id', NULL);
/
CALL add_table_column('gz_high_consume_confirm_line', 'delete_time', 'datetime', 'delete time', NULL);
/
CALL add_table_column('gz_high_consume_confirm_bill', 'delete_by', 'varchar(64)', 'deleter user_id', NULL);
/
CALL add_table_column('gz_high_consume_confirm_bill', 'delete_time', 'datetime', 'delete time', NULL);
/
CALL add_table_column('sys_print_doc_rows', 'delete_by', 'varchar(64)', 'deleter user_id', NULL);
/
CALL add_table_column('sys_print_doc_rows', 'delete_time', 'datetime', 'delete time', NULL);
/
CALL add_table_column('spd_foundation_data_snapshot', 'delete_by', 'varchar(64)', 'deleter user_id', NULL);
/
CALL add_table_column('spd_foundation_data_snapshot', 'delete_time', 'datetime', 'delete time', NULL);
/
CALL add_table_column('purchase_price_adjust', 'delete_by', 'varchar(64)', 'deleter user_id', NULL);
/
CALL add_table_column('purchase_price_adjust', 'delete_time', 'datetime', 'delete time', NULL);
/
CALL add_table_column('purchase_price_adjust_entry', 'delete_by', 'varchar(64)', 'deleter user_id', NULL);
/
CALL add_table_column('purchase_price_adjust_entry', 'delete_time', 'datetime', 'delete time', NULL);
/

-- ========== equipment/sb audit name (mirrored for SqlInitRunner) ==========
CALL add_table_column('equipment_accessory', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('equipment_accessory', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('equipment_accessory', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('equipment_accessory_io', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('equipment_accessory_io', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('equipment_accessory_io', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('equipment_accessory_io_entry', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('equipment_accessory_io_entry', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('equipment_accessory_stock', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('equipment_accessory_stock', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('equipment_accessory_stock', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('equipment_adverse_event', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('equipment_adverse_event', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('equipment_adverse_event', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('equipment_file', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('equipment_file', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('equipment_info', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('equipment_info', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('equipment_purchase_application', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('equipment_purchase_application', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('equipment_return', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('equipment_return', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('equipment_storage', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('equipment_storage', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('fd_category68', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('fd_category68', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('fd_equipment_category', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('fd_equipment_category', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('fd_equipment_dict', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('fd_equipment_dict', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('sb_asset_category', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('sb_asset_category', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('sb_asset_inventory', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('sb_asset_inventory', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('sb_asset_inventory', 'audit_by_name', 'varchar(64)', 'auditor user_name snapshot', NULL);
/
CALL add_table_column('sb_asset_inventory_item', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('sb_asset_inventory_item', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('sb_asset_inventory_item_print', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('sb_asset_inventory_item_print', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('sb_asset_print_log', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('sb_asset_print_log', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('sb_asset_print_task', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('sb_asset_print_task', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('sb_asset_print_task_item', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('sb_asset_print_task_item', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('sb_customer', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('sb_customer', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('sb_customer', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('sb_customer_asset_ledger', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('sb_customer_asset_ledger', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('sb_customer_category68', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('sb_customer_category68', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('sb_customer_menu', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('sb_customer_menu', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('sb_customer_menu_period_log', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('sb_customer_money_scale_audit', 'audit_by_name', 'varchar(64)', 'auditor user_name snapshot', NULL);
/
CALL add_table_column('sb_customer_money_scale_audit', 'apply_by_name', 'varchar(64)', 'applicant user_name snapshot', NULL);
/
CALL add_table_column('sb_customer_period_log', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('sb_equipment_brand', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('sb_equipment_brand', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('sb_equipment_manufacturer', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('sb_equipment_manufacturer', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('sb_equipment_supplier', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('sb_equipment_supplier', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('sb_measuring_category', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('sb_measuring_category', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('sb_menu', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('sb_menu', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('sb_menu', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('sb_role', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('sb_role', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('sb_role', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('sb_role_menu', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('sb_tenant_setting', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('sb_tenant_setting', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('sb_tenant_setting', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('sb_user_permission_dept', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('sb_user_permission_dept', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('sb_user_permission_menu', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('sb_user_permission_menu', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('sb_user_permission_warehouse', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('sb_user_permission_warehouse', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('sb_user_role', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('sb_work_group', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('sb_work_group', 'update_by_name', 'varchar(64)', 'updater user_name snapshot', NULL);
/
CALL add_table_column('sb_work_group', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('sb_work_group_dept', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('sb_work_group_dept', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('sb_work_group_menu', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('sb_work_group_menu', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('sb_work_group_user', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('sb_work_group_user', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/
CALL add_table_column('sb_work_group_warehouse', 'create_by_name', 'varchar(64)', 'creator user_name snapshot', NULL);
/
CALL add_table_column('sb_work_group_warehouse', 'delete_by_name', 'varchar(64)', 'deleter user_name snapshot', NULL);
/

-- ========== gap-fill Mapper-selected *_name missing in DB ==========
CALL add_table_column('fd_department', 'delete_by_name', 'varchar(64)', '删除者user_name', NULL);
/
CALL add_table_column('fd_material', 'audit_by_name', 'varchar(64)', '审核人user_name', NULL);
/
CALL add_table_column('fd_warehouse', 'delete_by_name', 'varchar(64)', '删除者user_name', NULL);
/
CALL add_table_column('gz_refund_stock_entry', 'audit_by_name', 'varchar(64)', '审核人user_name', NULL);
/
CALL add_table_column('gz_traceability_entry', 'audit_by_name', 'varchar(64)', '审核人user_name', NULL);
/
CALL add_table_column('purchase_price_adjust_entry', 'audit_by_name', 'varchar(64)', '审核人user_name', NULL);
/
CALL add_table_column('stk_io_bill_entry', 'audit_by_name', 'varchar(64)', '审核人user_name', NULL);
/
CALL add_table_column('stk_io_stocktaking_entry', 'audit_by_name', 'varchar(64)', '审核人user_name', NULL);
/
CALL add_table_column('supp_settlement_bill_entry', 'create_by_name', 'varchar(64)', '创建者user_name', NULL);
/
CALL add_table_column('supp_settlement_bill_entry', 'update_by_name', 'varchar(64)', '更新者user_name', NULL);
/
CALL add_table_column('sys_user', 'delete_by_name', 'varchar(64)', '删除者user_name', NULL);
/
CALL add_table_column('t_hc_ks_xh_entry_ref', 'audit_by_name', 'varchar(64)', '审核人user_name', NULL);
/
CALL add_table_column('t_hc_ks_xh_entry_ref', 'delete_by_name', 'varchar(64)', '删除者user_name', NULL);
/
CALL add_table_column('t_hc_ks_xh_entry_ref', 'update_by_name', 'varchar(64)', '更新者user_name', NULL);
/
CALL add_table_column('wh_settlement_bill_entry', 'create_by_name', 'varchar(64)', '创建者user_name', NULL);
/
CALL add_table_column('wh_settlement_bill_entry', 'update_by_name', 'varchar(64)', '更新者user_name', NULL);
/
/
-- 库存单据引用选择窗：整单作废 / 明细作废（与仓库申请 void 语义对齐）
CALL add_table_column('stk_io_bill', 'void_whole_flag', 'int NOT NULL DEFAULT 0', '整单作废：0否 1是', '0');
/
CALL add_table_column('stk_io_bill', 'void_whole_by', 'varchar(64)', '整单作废人user_id', NULL);
/
CALL add_table_column('stk_io_bill', 'void_whole_by_name', 'varchar(64)', '整单作废人user_name', NULL);
/
CALL add_table_column('stk_io_bill', 'void_whole_time', 'datetime', '整单作废时间', NULL);
/
CALL add_table_column('stk_io_bill', 'void_whole_reason', 'varchar(500)', '整单作废原因', NULL);
/
CALL add_table_column('stk_io_bill_entry', 'line_void_status', 'int NOT NULL DEFAULT 0', '明细作废状态：0正常 1已作废', '0');
/
CALL add_table_column('stk_io_bill_entry', 'line_void_qty', 'decimal(18,6) NOT NULL DEFAULT 0', '累计作废数量', '0');
/
CALL add_table_column('stk_io_bill_entry', 'line_void_by', 'varchar(64)', '明细作废人user_id', NULL);
/
CALL add_table_column('stk_io_bill_entry', 'line_void_by_name', 'varchar(64)', '明细作废人user_name', NULL);
/
CALL add_table_column('stk_io_bill_entry', 'line_void_time', 'datetime', '明细作废时间', NULL);
/
CALL add_table_column('stk_io_bill_entry', 'line_void_reason', 'varchar(500)', '明细作废原因', NULL);
/
CALL add_table_column('gz_shipment', 'tk_ref_status', 'int NOT NULL DEFAULT 0', '备货出库被退库引用状态：0未引用 1部分 2全部', '0');
/
CALL add_table_column('gz_refund_stock', 'ship_ref_status', 'int NOT NULL DEFAULT 0', '备货退库被出库引用状态：0未引用 1部分 2全部', '0');
/
CALL add_table_column('gz_order', 'th_ref_status', 'int NOT NULL DEFAULT 0', '备货验收被退货引用状态：0未引用 1部分 2全部', '0');
/

-- ========== SCHEMA-GAP 2026-12-02: purchase_contract ��չ�ֶΣ���ͬ����/����/�б��/��ϵ��Ϣ�� ==========
CALL add_table_column('purchase_contract', 'contract_type', 'varchar(16) DEFAULT ''renew''', '��ͬ���� renew��ǩ new��ǩ', 'renew');
/
CALL add_table_column('purchase_contract', 'contract_name', 'varchar(200)', '��ͬ����', NULL);
/
CALL add_table_column('purchase_contract', 'bid_no', 'varchar(64)', '�б��', NULL);
/
CALL add_table_column('purchase_contract', 'contact_name', 'varchar(64)', '��ϵ��', NULL);
/
CALL add_table_column('purchase_contract', 'contact_phone', 'varchar(32)', '��ϵ�绰', NULL);
/
CALL add_table_column('purchase_contract', 'company_address', 'varchar(200)', '��˾��ַ', NULL);
/
CALL add_table_column('purchase_contract', 'social_credit_code', 'varchar(64)', '���ͳһ����', NULL);
/
-- ========== SCHEMA-GAP 2026-12-04: purchase_contract PDF attachment ==========
CALL add_table_column('purchase_contract', 'pdf_file_name', 'varchar(255)', 'contract pdf original name', NULL);
/
CALL add_table_column('purchase_contract', 'pdf_file_path', 'varchar(500)', 'contract pdf path', NULL);
/
CALL add_table_column('purchase_contract', 'pdf_files', 'text', 'contract pdf files json', NULL);
/
-- ========== SCHEMA-GAP 2026-12-16: purchase_contract 审计姓名列（table.sql 已有；存量 upgrade 补齐） ==========
CALL add_table_column('purchase_contract', 'create_by_name', 'varchar(64)', 'applicant name', NULL);
/
CALL add_table_column('purchase_contract', 'update_by_name', 'varchar(64)', 'updater name', NULL);
/
CALL add_table_column('purchase_contract', 'delete_by_name', 'varchar(64)', 'deleter name', NULL);
/
CALL add_table_column('purchase_contract', 'audit_by_name', 'varchar(64)', 'auditor name', NULL);
/
CALL add_table_column('purchase_contract_entry', 'create_by_name', 'varchar(64)', 'creator name', NULL);
/
CALL add_table_column('purchase_contract_entry', 'update_by_name', 'varchar(64)', 'updater name', NULL);
/
CALL add_table_column('purchase_contract_entry', 'delete_by_name', 'varchar(64)', 'deleter name', NULL);
/

-- ========== SCHEMA-GAP 2026-12-08: fd_material 文本列扩容（导入规格超长导致 Data truncation） ==========
ALTER TABLE fd_material MODIFY COLUMN `speci` varchar(500) DEFAULT NULL COMMENT '规格';
/
ALTER TABLE fd_material MODIFY COLUMN `model` varchar(255) DEFAULT NULL COMMENT '型号';
/
ALTER TABLE fd_material MODIFY COLUMN `name` varchar(255) DEFAULT NULL COMMENT '耗材名称';
/
ALTER TABLE fd_material MODIFY COLUMN `package_speci` varchar(255) DEFAULT NULL COMMENT '包装规格';
/
ALTER TABLE fd_material MODIFY COLUMN `medical_name` varchar(255) DEFAULT NULL COMMENT '医保名称';
/
ALTER TABLE fd_material MODIFY COLUMN `register_name` varchar(255) DEFAULT NULL COMMENT '注册证名称';
/
ALTER TABLE fd_material MODIFY COLUMN `referred_name` varchar(255) DEFAULT NULL COMMENT '拼音简码';
/
ALTER TABLE fd_material MODIFY COLUMN `brand` varchar(150) DEFAULT NULL COMMENT '品牌';
/

-- ========== SCHEMA-GAP 2026-12-16: 用户界面个性化配置（首页/列设置；存量库 upgrade 必含） ==========
CREATE TABLE IF NOT EXISTS `sys_user_ui_config` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `config_key` varchar(128) NOT NULL COMMENT '配置键',
  `config_value` mediumtext COMMENT '配置值',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_ui_config` (`user_id`, `config_key`),
  KEY `idx_user_ui_config_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户界面个性化配置';
/

-- ========== SCHEMA-GAP 2026-12-16: 参数组织机构覆盖表（table.sql 已有；存量 upgrade 必含） ==========
CREATE TABLE IF NOT EXISTS `sys_config_tenant` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `tenant_id` varchar(64) NOT NULL COMMENT '组织机构ID(sb_customer.customer_id)',
  `config_key` varchar(100) NOT NULL COMMENT '参数键名',
  `config_name` varchar(100) DEFAULT NULL COMMENT '参数名称(可选)',
  `config_value` varchar(500) DEFAULT NULL COMMENT '参数键值(本院覆盖)',
  `config_type` char(1) DEFAULT 'N' COMMENT '系统内置(覆盖行一般为N)',
  `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_by_name` varchar(64) DEFAULT NULL COMMENT '创建者名称',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_by_name` varchar(64) DEFAULT NULL COMMENT '更新者名称',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_sys_config_tenant_key` (`tenant_id`, `config_key`),
  KEY `idx_sys_config_tenant_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='参数配置-组织机构覆盖';
/

-- ========== SCHEMA-GAP 2026-12-16: 发票复核/移交列（同源 stk_io_bill_invoice_review.sql；须进 upgrade） ==========
CALL add_table_column('stk_io_bill', 'review_status', 'int DEFAULT 0', '发票复核状态 0未复核 1已复核', '0');
/
CALL add_table_column('stk_io_bill', 'review_by', 'varchar(64)', '发票复核人账号', NULL);
/
CALL add_table_column('stk_io_bill', 'review_by_name', 'varchar(64)', '发票复核人姓名', NULL);
/
CALL add_table_column('stk_io_bill', 'review_date', 'varchar(32)', '发票复核时间', NULL);
/
CALL add_table_column('stk_io_bill', 'transfer_status', 'int DEFAULT 0', '发票移交状态 0未移交 1已移交', '0');
/
CALL add_table_column('stk_io_bill', 'transfer_by', 'varchar(64)', '发票移交人账号', NULL);
/
CALL add_table_column('stk_io_bill', 'transfer_by_name', 'varchar(64)', '发票移交人姓名', NULL);
/
CALL add_table_column('stk_io_bill', 'transfer_date', 'varchar(32)', '发票移交时间', NULL);
/
