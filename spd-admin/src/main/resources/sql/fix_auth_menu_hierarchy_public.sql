-- =============================================================================
-- 公共：授权树菜单归拢与脏数据清理
-- 1) 订单审查/发布 → 订单管理
-- 2) 废弃 gzShipment（menu_1193/stockApply 等）停用
-- 3) 装备字典整枝删除（不再归拢/恢复）
-- 可重复执行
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

-- ---------- 2) 废弃高值 gzShipment 脏菜单（名称被写成 0/1/2/3/4，path=menu_xxxx/stockApply）----------
-- 正式入口：高值管理 → 备货管理（1192）下的备货验收/出库/退库/退货
UPDATE sys_menu
SET status = '1',
    visible = '1',
    update_by = '1',
    update_time = NOW()
WHERE menu_id IN (1193, 1199, 1200, 1201, 1202)
   OR parent_id IN (1199, 1200, 1201, 1202)
   OR (component IS NOT NULL AND component LIKE 'gzShipment/%');

-- ---------- 3) 装备字典：公共需求已删除（页面+按钮+授权），见 remove_equipment_dict_menu_public.sql ----------
-- 若本脚本被重跑，同样清除残留，避免再次恢复
DELETE FROM sys_role_menu WHERE menu_id IN (1347,3436,3437,3438,3439,3440,3441)
   OR menu_id IN (SELECT menu_id FROM (SELECT menu_id FROM sys_menu WHERE component = 'foundation/equipmentDict/index' OR IFNULL(perms,'') LIKE 'foundation:equipmentDict:%' OR menu_name LIKE '%装备字典%') x);
DELETE FROM sys_user_menu WHERE menu_id IN (1347,3436,3437,3438,3439,3440,3441)
   OR menu_id IN (SELECT menu_id FROM (SELECT menu_id FROM sys_menu WHERE component = 'foundation/equipmentDict/index' OR IFNULL(perms,'') LIKE 'foundation:equipmentDict:%' OR menu_name LIKE '%装备字典%') x);
DELETE FROM sys_post_menu WHERE menu_id IN (1347,3436,3437,3438,3439,3440,3441)
   OR menu_id IN (SELECT menu_id FROM (SELECT menu_id FROM sys_menu WHERE component = 'foundation/equipmentDict/index' OR IFNULL(perms,'') LIKE 'foundation:equipmentDict:%' OR menu_name LIKE '%装备字典%') x);
DELETE FROM hc_customer_menu WHERE menu_id IN (1347,3436,3437,3438,3439,3440,3441)
   OR menu_id IN (SELECT menu_id FROM (SELECT menu_id FROM sys_menu WHERE component = 'foundation/equipmentDict/index' OR IFNULL(perms,'') LIKE 'foundation:equipmentDict:%' OR menu_name LIKE '%装备字典%') x);
DELETE FROM sys_menu WHERE menu_id IN (1347,3436,3437,3438,3439,3440,3441)
   OR component = 'foundation/equipmentDict/index'
   OR IFNULL(perms,'') LIKE 'foundation:equipmentDict:%'
   OR menu_name LIKE '%装备字典%';
