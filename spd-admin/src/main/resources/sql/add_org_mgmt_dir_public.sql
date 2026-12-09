-- 公共：系统管理下新增二级目录「机构管理」，迁入组织机构维护、客户菜单功能管理
-- menu_id=4046；重新登录后分栏可见「机构管理」

SET @system_root := (
  SELECT m.menu_id FROM sys_menu m
  WHERE m.parent_id = 0 AND m.menu_type = 'M' AND m.path = 'system'
  ORDER BY m.menu_id LIMIT 1
);
SET @org_mgmt := 4046;

INSERT INTO sys_menu (
  menu_id, menu_name, parent_id, order_num, path, component, query,
  is_frame, is_cache, menu_type, visible, status, perms, icon,
  create_by, create_time, update_by, update_time, remark,
  is_platform, default_open_to_customer
)
SELECT
  @org_mgmt, '机构管理', @system_root, 15, 'orgMgmt', NULL, NULL,
  1, 0, 'M', '0', '0', '', 'tree',
  'admin', NOW(), '1', NOW(), '组织机构维护/客户菜单功能管理',
  '1', '0'
FROM DUAL
WHERE @system_root IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = @org_mgmt);

UPDATE sys_menu
SET parent_id = @system_root,
    order_num = 15,
    menu_name = '机构管理',
    path = 'orgMgmt',
    component = NULL,
    menu_type = 'M',
    visible = '0',
    status = '0',
    is_platform = '1',
    default_open_to_customer = '0',
    icon = 'tree',
    update_by = '1',
    update_time = NOW()
WHERE menu_id = @org_mgmt;

-- 迁入两页（保持平台菜单）
UPDATE sys_menu
SET parent_id = @org_mgmt,
    order_num = 1,
    is_platform = '1',
    default_open_to_customer = '0',
    update_by = '1',
    update_time = NOW()
WHERE menu_id = 2100;

UPDATE sys_menu
SET parent_id = @org_mgmt,
    order_num = 2,
    is_platform = '1',
    default_open_to_customer = '0',
    update_by = '1',
    update_time = NOW()
WHERE menu_id = 2101;

-- 有子菜单授权的角色/用户/岗位补上目录，便于组树
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT DISTINCT rm.role_id, @org_mgmt
FROM sys_role_menu rm
WHERE rm.menu_id IN (2100, 2101);

INSERT IGNORE INTO sys_user_menu (user_id, menu_id, tenant_id)
SELECT DISTINCT um.user_id, @org_mgmt, COALESCE(NULLIF(um.tenant_id, ''), u.customer_id)
FROM sys_user_menu um
JOIN sys_user u ON u.user_id = um.user_id
WHERE um.menu_id IN (2100, 2101);

INSERT INTO sys_post_menu (post_id, menu_id, tenant_id)
SELECT DISTINCT pm.post_id, @org_mgmt, pm.tenant_id
FROM sys_post_menu pm
WHERE pm.menu_id IN (2100, 2101)
  AND NOT EXISTS (
    SELECT 1 FROM sys_post_menu x
    WHERE x.post_id = pm.post_id AND x.menu_id = @org_mgmt
      AND IFNULL(x.tenant_id, '') = IFNULL(pm.tenant_id, '')
  );
