-- 采购合同主表扩展字段（公共）
-- 【启动补全】已并入 mysql/material/column.sql（SqlInitRunner 重启自动执行）；本文件保留作手工对照

CALL add_table_column('purchase_contract', 'contract_type', 'varchar(16) DEFAULT ''renew''', '合同类型 renew续签 new新签', 'renew');
/
CALL add_table_column('purchase_contract', 'contract_name', 'varchar(200)', '合同名称', NULL);
/
CALL add_table_column('purchase_contract', 'bid_no', 'varchar(64)', '中标号', NULL);
/
CALL add_table_column('purchase_contract', 'contact_name', 'varchar(64)', '联系人', NULL);
/
CALL add_table_column('purchase_contract', 'contact_phone', 'varchar(32)', '联系电话', NULL);
/
CALL add_table_column('purchase_contract', 'company_address', 'varchar(200)', '公司地址', NULL);
/
CALL add_table_column('purchase_contract', 'social_credit_code', 'varchar(64)', '社会统一代码', NULL);
/
