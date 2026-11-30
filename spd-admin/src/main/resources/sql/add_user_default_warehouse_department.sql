-- 用户默认仓库/科室（业务页下拉默认选中；与仓库/科室权限表无关）
-- SqlInitRunner / 手工执行均可
CALL add_table_column('sys_user', 'default_warehouse_id', 'bigint', 'default warehouse id for business pages', NULL);
/
CALL add_table_column('sys_user', 'default_department_id', 'bigint', 'default department id for business pages', NULL);
/
