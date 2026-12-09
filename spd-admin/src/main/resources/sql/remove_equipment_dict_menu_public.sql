-- =============================================================================
-- 公共：删除「装备字典」整枝（页面 + 按钮 + 授权）
-- 覆盖历史菜单 1347、menu.sql 种子 3436–3441，以及同 component/perms 的残留行
-- 附：授权树「资产分类」实为 1551（category68），应改名为「68分类维护」并挂到分类维护(3957)
-- MySQL 8+；执行后重新登录
-- =============================================================================

-- ---------- 1) 授权清理 ----------
DELETE FROM sys_role_menu
WHERE menu_id IN (
  SELECT menu_id FROM (
    WITH RECURSIVE t AS (
      SELECT menu_id FROM sys_menu
      WHERE menu_id IN (1347, 3436, 3437, 3438, 3439, 3440, 3441)
         OR component = 'foundation/equipmentDict/index'
         OR IFNULL(perms, '') LIKE 'foundation:equipmentDict:%'
         OR menu_name LIKE '%装备字典%'
      UNION ALL
      SELECT m.menu_id FROM sys_menu m JOIN t ON m.parent_id = t.menu_id
    )
    SELECT menu_id FROM t
  ) x
);

DELETE FROM sys_user_menu
WHERE menu_id IN (
  SELECT menu_id FROM (
    WITH RECURSIVE t AS (
      SELECT menu_id FROM sys_menu
      WHERE menu_id IN (1347, 3436, 3437, 3438, 3439, 3440, 3441)
         OR component = 'foundation/equipmentDict/index'
         OR IFNULL(perms, '') LIKE 'foundation:equipmentDict:%'
         OR menu_name LIKE '%装备字典%'
      UNION ALL
      SELECT m.menu_id FROM sys_menu m JOIN t ON m.parent_id = t.menu_id
    )
    SELECT menu_id FROM t
  ) x
);

DELETE FROM sys_post_menu
WHERE menu_id IN (
  SELECT menu_id FROM (
    WITH RECURSIVE t AS (
      SELECT menu_id FROM sys_menu
      WHERE menu_id IN (1347, 3436, 3437, 3438, 3439, 3440, 3441)
         OR component = 'foundation/equipmentDict/index'
         OR IFNULL(perms, '') LIKE 'foundation:equipmentDict:%'
         OR menu_name LIKE '%装备字典%'
      UNION ALL
      SELECT m.menu_id FROM sys_menu m JOIN t ON m.parent_id = t.menu_id
    )
    SELECT menu_id FROM t
  ) x
);

DELETE FROM hc_customer_menu
WHERE menu_id IN (
  SELECT menu_id FROM (
    WITH RECURSIVE t AS (
      SELECT menu_id FROM sys_menu
      WHERE menu_id IN (1347, 3436, 3437, 3438, 3439, 3440, 3441)
         OR component = 'foundation/equipmentDict/index'
         OR IFNULL(perms, '') LIKE 'foundation:equipmentDict:%'
         OR menu_name LIKE '%装备字典%'
      UNION ALL
      SELECT m.menu_id FROM sys_menu m JOIN t ON m.parent_id = t.menu_id
    )
    SELECT menu_id FROM t
  ) x
);

-- ---------- 2) 删菜单：先按钮后页面 ----------
DELETE FROM sys_menu
WHERE menu_type = 'F'
  AND (
    parent_id IN (1347, 3436)
    OR IFNULL(perms, '') LIKE 'foundation:equipmentDict:%'
    OR menu_name LIKE '%装备字典%'
  );

DELETE FROM sys_menu
WHERE menu_id IN (1347, 3436, 3437, 3438, 3439, 3440, 3441)
   OR component = 'foundation/equipmentDict/index'
   OR IFNULL(perms, '') LIKE 'foundation:equipmentDict:%'
   OR menu_name LIKE '%装备字典%';

-- ---------- 3) 1551「资产分类」→「68分类维护」（与装备字典不是同一菜单）----------
UPDATE sys_menu
SET menu_name = '68分类维护',
    parent_id = 3957,
    order_num = 7,
    path = 'category68',
    component = 'foundation/category68/index',
    menu_type = 'C',
    visible = '0',
    status = '0',
    perms = IFNULL(NULLIF(perms, ''), 'foundation:category68:list'),
    is_platform = '0',
    default_open_to_customer = '1',
    update_by = '1',
    update_time = NOW()
WHERE menu_id = 1551
   OR (component = 'foundation/category68/index' AND menu_type = 'C');

UPDATE sys_menu
SET parent_id = 1551,
    visible = '0',
    status = '0',
    is_platform = '0',
    update_by = '1',
    update_time = NOW()
WHERE menu_type = 'F'
  AND (parent_id = 1551 OR IFNULL(perms, '') LIKE 'foundation:category68:%');

-- ---------- 4) 核对 ----------
-- SELECT menu_id, menu_name, component, perms FROM sys_menu
-- WHERE menu_id IN (1347,3436,1551) OR component IN ('foundation/equipmentDict/index','foundation/category68/index')
--    OR IFNULL(perms,'') LIKE 'foundation:equipmentDict:%' OR menu_name LIKE '%装备字典%' OR menu_name LIKE '%资产分类%';
