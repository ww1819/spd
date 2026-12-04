-- 合同报表查询（挂在合同管理 3993 下，排在合同审批后）
-- 菜单 3996；权限 caigou:contract:report
-- 【启动补全】已并入 mysql/material/menu.sql；本文件保留作手工对照

SET @purchase_root := (
  SELECT menu_id FROM sys_menu
  WHERE menu_name = '采购管理' AND menu_type = 'M' AND (parent_id = 0 OR parent_id IS NULL)
  ORDER BY menu_id LIMIT 1
);
SET @contract_dir := 3993;
SET @contract_apply := 3994;
SET @contract_audit := 3995;
SET @contract_report := 3996;

INSERT INTO sys_menu (
  menu_id, menu_name, parent_id, order_num, path, component, query,
  is_frame, is_cache, menu_type, visible, status, perms, icon,
  create_by, create_time, update_by, update_time, remark,
  is_platform, default_open_to_customer
)
SELECT
  @contract_report, '合同报表查询', @contract_dir, 3, 'purchaseContractReport', 'caigou/contract/report/index', NULL,
  1, 0, 'C', '0', '0', 'caigou:contract:report', 'chart',
  'admin', NOW(), '1', NOW(), '采购合同报表查询',
  '0', '1'
FROM DUAL
WHERE @purchase_root IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = @contract_report);

UPDATE sys_menu
SET parent_id = @contract_dir,
    order_num = 3,
    menu_name = '合同报表查询',
    path = 'purchaseContractReport',
    component = 'caigou/contract/report/index',
    menu_type = 'C',
    perms = 'caigou:contract:report',
    visible = '0',
    status = '0',
    is_platform = '0',
    default_open_to_customer = '1',
    icon = IFNULL(NULLIF(icon, ''), 'chart'),
    remark = '采购合同报表查询',
    update_by = '1',
    update_time = NOW()
WHERE menu_id = @contract_report;

INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT DISTINCT rm.role_id, @contract_report
FROM sys_role_menu rm
WHERE rm.menu_id IN (@contract_dir, @contract_apply, @contract_audit, @purchase_root);

INSERT IGNORE INTO sys_user_menu (user_id, menu_id)
SELECT DISTINCT um.user_id, @contract_report
FROM sys_user_menu um
WHERE um.menu_id IN (@contract_dir, @contract_apply, @contract_audit, @purchase_root);
