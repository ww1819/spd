-- =============================================================================
-- 公共：删除「装备字典」整枝（页面 + 按钮 + 授权）
-- 覆盖历史菜单 1347、menu.sql 种子 3436–3441，以及同 component/perms 的残留行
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

-- ---------- 3) 核对 ----------
-- SELECT menu_id, menu_name, component, perms FROM sys_menu
-- WHERE menu_id IN (1347,3436) OR component = 'foundation/equipmentDict/index'
--    OR IFNULL(perms,'') LIKE 'foundation:equipmentDict:%' OR menu_name LIKE '%装备字典%';
