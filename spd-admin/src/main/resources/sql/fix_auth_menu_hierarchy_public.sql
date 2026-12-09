-- =============================================================================
-- 公共：授权树菜单归拢（订单审查 → 订单管理；装备字典按钮 → 装备字典）
-- 可重复执行；执行后重新打开组织机构「授权」即可
-- =============================================================================

USE aspt;

-- ---------- 1) 订单审查 / 订单发布 → 订单管理(3947) ----------
SET @order_mgmt := (
  SELECT menu_id FROM sys_menu
  WHERE menu_id = 3947
     OR (menu_type = 'M' AND path = 'orderMgmt')
     OR (menu_type = 'M' AND menu_name = '订单管理')
  ORDER BY CASE WHEN menu_id = 3947 THEN 0 ELSE 1 END, menu_id
  LIMIT 1
);

UPDATE sys_menu
SET parent_id = @order_mgmt,
    order_num = 1,
    path = 'shenhe',
    component = 'caigou/shenhe/index',
    menu_type = 'C',
    visible = '0',
    status = '0',
    update_by = '1',
    update_time = NOW()
WHERE @order_mgmt IS NOT NULL
  AND (
    menu_id = 3196
    OR (menu_type = 'C' AND component = 'caigou/shenhe/index')
  );

UPDATE sys_menu
SET parent_id = @order_mgmt,
    order_num = 2,
    update_by = '1',
    update_time = NOW()
WHERE @order_mgmt IS NOT NULL
  AND (
    menu_id = 1432
    OR (menu_type = 'C' AND component = 'caigou/publish/index')
  );

-- ---------- 2) 装备字典页面 + 按钮归拢到基础资料 ----------
SET @foundation_root := (
  SELECT m.menu_id FROM sys_menu m
  WHERE m.menu_type = 'M' AND (m.path = 'foundation' OR m.menu_name = '基础资料')
  ORDER BY CASE WHEN m.parent_id = 0 THEN 0 ELSE 1 END, m.menu_id
  LIMIT 1
);
SET @foundation_biz := (
  SELECT m.menu_id FROM sys_menu m
  WHERE m.menu_type = 'M'
    AND (m.menu_id = 3953 OR m.path = 'foundationBiz' OR m.menu_name = '基础资料')
  ORDER BY CASE WHEN m.menu_id = 3953 THEN 0 WHEN m.path = 'foundationBiz' THEN 1 ELSE 2 END, m.menu_id
  LIMIT 1
);

-- 确保装备字典 C 菜单存在且名称正确
INSERT INTO sys_menu (
  menu_id, menu_name, parent_id, order_num, path, component, `query`,
  is_frame, is_cache, menu_type, visible, status, perms, icon,
  create_by, create_time, update_by, update_time, remark,
  is_platform, default_open_to_customer
)
SELECT
  3436, '装备字典',
  COALESCE(@foundation_biz, @foundation_root, 1),
  (SELECT IFNULL(MAX(order_num), 0) + 1 FROM sys_menu x
   WHERE x.parent_id = COALESCE(@foundation_biz, @foundation_root, 1)),
  'equipmentDict', 'foundation/equipmentDict/index', NULL,
  1, 0, 'C', '0', '0', 'foundation:equipmentDict:list', 'education',
  'admin', NOW(), '1', NOW(), 'FdEquipmentDictController',
  '0', '1'
FROM DUAL
WHERE NOT EXISTS (
  SELECT 1 FROM sys_menu
  WHERE menu_type = 'C' AND component = 'foundation/equipmentDict/index'
)
ON DUPLICATE KEY UPDATE
  menu_name = '装备字典',
  parent_id = COALESCE(@foundation_biz, @foundation_root, parent_id),
  path = 'equipmentDict',
  component = 'foundation/equipmentDict/index',
  perms = 'foundation:equipmentDict:list',
  visible = '0',
  status = '0',
  is_platform = '0',
  default_open_to_customer = '1',
  update_by = '1',
  update_time = NOW();

UPDATE sys_menu
SET menu_name = '装备字典',
    parent_id = COALESCE(@foundation_biz, @foundation_root, parent_id),
    path = 'equipmentDict',
    component = 'foundation/equipmentDict/index',
    perms = IFNULL(NULLIF(perms, ''), 'foundation:equipmentDict:list'),
    menu_type = 'C',
    visible = '0',
    status = '0',
    is_platform = '0',
    default_open_to_customer = '1',
    update_by = '1',
    update_time = NOW()
WHERE menu_id = 3436
   OR (menu_type = 'C' AND component = 'foundation/equipmentDict/index');

SET @eq_dict_menu := (
  SELECT menu_id FROM sys_menu
  WHERE menu_type = 'C' AND component = 'foundation/equipmentDict/index'
  ORDER BY menu_id DESC
  LIMIT 1
);

UPDATE sys_menu
SET parent_id = @eq_dict_menu,
    menu_name = CASE perms
      WHEN 'foundation:equipmentDict:add' THEN '装备字典新增'
      WHEN 'foundation:equipmentDict:edit' THEN '装备字典修改'
      WHEN 'foundation:equipmentDict:export' THEN '装备字典导出'
      WHEN 'foundation:equipmentDict:import' THEN '装备字典导入'
      WHEN 'foundation:equipmentDict:remove' THEN '装备字典删除'
      ELSE menu_name
    END,
    visible = '0',
    status = '0',
    update_by = '1',
    update_time = NOW()
WHERE @eq_dict_menu IS NOT NULL
  AND menu_type = 'F'
  AND perms LIKE 'foundation:equipmentDict:%';

-- 核对
-- SELECT menu_id, parent_id, menu_name, menu_type, component, perms
-- FROM sys_menu
-- WHERE component IN ('caigou/shenhe/index','caigou/publish/index','foundation/equipmentDict/index')
--    OR perms LIKE 'foundation:equipmentDict:%'
--    OR menu_id IN (3196,3436,3947,3953)
-- ORDER BY parent_id, order_num, menu_id;
