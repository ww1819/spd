-- 合同管理分栏：新增合同 / 合同审批（挂在采购管理下，排在调价管理后）
-- 目录 3993；新增合同 3994；合同审批 3995

SET @purchase_root := (
  SELECT m.menu_id FROM sys_menu m
  WHERE m.parent_id = 0 AND m.menu_type = 'M'
    AND (m.path = 'purchase' OR m.menu_name = '采购管理')
    AND (m.visible = '0' OR m.visible IS NULL)
    AND (m.status = '0' OR m.status IS NULL)
  ORDER BY m.menu_id LIMIT 1
);
SET @price_adjust_dir := 3979;
SET @contract_dir := 3993;
SET @contract_apply := 3994;
SET @contract_audit := 3995;

-- 0) 合同管理目录
INSERT INTO sys_menu (
  menu_id, menu_name, parent_id, order_num, path, component, query,
  is_frame, is_cache, menu_type, visible, status, perms, icon,
  create_by, create_time, update_by, update_time, remark,
  is_platform, default_open_to_customer
)
SELECT
  @contract_dir, '合同管理', @purchase_root, 13, 'contractDir', NULL, NULL,
  1, 0, 'M', '0', '0', '', 'documentation',
  'admin', NOW(), '1', NOW(), '采购管理分栏：合同管理',
  '0', '1'
FROM DUAL
WHERE @purchase_root IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = @contract_dir);

UPDATE sys_menu
SET parent_id = @purchase_root,
    order_num = 13,
    menu_name = '合同管理',
    path = 'contractDir',
    component = NULL,
    menu_type = 'M',
    visible = '0',
    status = '0',
    perms = '',
    is_platform = '0',
    default_open_to_customer = '1',
    icon = IFNULL(NULLIF(icon, ''), 'documentation'),
    remark = '采购管理分栏：合同管理',
    update_by = '1',
    update_time = NOW()
WHERE menu_id = @contract_dir
  AND @purchase_root IS NOT NULL;

-- 1) 新增合同
INSERT INTO sys_menu (
  menu_id, menu_name, parent_id, order_num, path, component, query,
  is_frame, is_cache, menu_type, visible, status, perms, icon,
  create_by, create_time, update_by, update_time, remark,
  is_platform, default_open_to_customer
)
SELECT
  @contract_apply, '新增合同', @contract_dir, 1, 'purchaseContract', 'caigou/contract/index', NULL,
  1, 0, 'C', '0', '0', 'caigou:contract:list', 'form',
  'admin', NOW(), '1', NOW(), '采购合同申请',
  '0', '1'
FROM DUAL
WHERE @purchase_root IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = @contract_apply);

UPDATE sys_menu
SET parent_id = @contract_dir,
    order_num = 1,
    menu_name = '新增合同',
    path = 'purchaseContract',
    component = 'caigou/contract/index',
    menu_type = 'C',
    perms = 'caigou:contract:list',
    visible = '0',
    status = '0',
    is_platform = '0',
    default_open_to_customer = '1',
    icon = IFNULL(NULLIF(icon, ''), 'form'),
    remark = '采购合同申请',
    update_by = '1',
    update_time = NOW()
WHERE menu_id = @contract_apply;

-- 2) 合同审批
INSERT INTO sys_menu (
  menu_id, menu_name, parent_id, order_num, path, component, query,
  is_frame, is_cache, menu_type, visible, status, perms, icon,
  create_by, create_time, update_by, update_time, remark,
  is_platform, default_open_to_customer
)
SELECT
  @contract_audit, '合同审批', @contract_dir, 2, 'purchaseContractAudit', 'caigou/contract/audit/index', NULL,
  1, 0, 'C', '0', '0', 'caigou:contract:audit', 'edit',
  'admin', NOW(), '1', NOW(), '采购合同审批',
  '0', '1'
FROM DUAL
WHERE @purchase_root IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = @contract_audit);

UPDATE sys_menu
SET parent_id = @contract_dir,
    order_num = 2,
    menu_name = '合同审批',
    path = 'purchaseContractAudit',
    component = 'caigou/contract/audit/index',
    menu_type = 'C',
    perms = 'caigou:contract:audit',
    visible = '0',
    status = '0',
    is_platform = '0',
    default_open_to_customer = '1',
    icon = IFNULL(NULLIF(icon, ''), 'edit'),
    remark = '采购合同审批',
    update_by = '1',
    update_time = NOW()
WHERE menu_id = @contract_audit;

-- 3) 角色：有调价管理或采购根权限的补合同菜单
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT DISTINCT rm.role_id, @contract_dir
FROM sys_role_menu rm
WHERE rm.menu_id IN (@price_adjust_dir, @purchase_root, 3980, 3981, 3982);

INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT DISTINCT rm.role_id, m.menu_id
FROM sys_role_menu rm
CROSS JOIN (
  SELECT @contract_apply AS menu_id
  UNION ALL SELECT @contract_audit
) m
WHERE rm.menu_id IN (@price_adjust_dir, @contract_dir, @purchase_root, 3980, 3981, 3982);

-- 4) 客户开放
INSERT INTO hc_customer_menu (tenant_id, menu_id, status, is_enabled, create_by, create_time)
SELECT c.tenant_id, t.menu_id, '0', '1', 'admin', NOW()
FROM (SELECT DISTINCT tenant_id FROM hc_customer_menu WHERE menu_id IN (@price_adjust_dir, @purchase_root, 3980)) c
CROSS JOIN (
  SELECT @contract_dir AS menu_id
  UNION ALL SELECT @contract_apply
  UNION ALL SELECT @contract_audit
) t
WHERE NOT EXISTS (
  SELECT 1 FROM hc_customer_menu h
  WHERE h.tenant_id = c.tenant_id AND h.menu_id = t.menu_id
);

-- 5) 用户菜单
INSERT IGNORE INTO sys_user_menu (user_id, menu_id, tenant_id)
SELECT DISTINCT um.user_id, t.menu_id, um.tenant_id
FROM sys_user_menu um
CROSS JOIN (
  SELECT @contract_dir AS menu_id
  UNION ALL SELECT @contract_apply
  UNION ALL SELECT @contract_audit
) t
WHERE um.menu_id IN (@price_adjust_dir, @contract_dir, @purchase_root, 3980, 3981, 3982);
