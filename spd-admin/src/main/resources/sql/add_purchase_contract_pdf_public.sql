-- 采购合同 PDF 附件字段（公共）
-- 【启动补全】已并入 mysql/material/column.sql（SqlInitRunner 重启自动执行）；本文件保留作手工对照

CALL add_table_column('purchase_contract', 'pdf_file_name', 'varchar(255)', '合同PDF原始文件名', NULL);
/
CALL add_table_column('purchase_contract', 'pdf_file_path', 'varchar(500)', '合同PDF存储路径', NULL);
/
CALL add_table_column('purchase_contract', 'pdf_files', 'text', '合同PDF附件列表JSON', NULL);
/
