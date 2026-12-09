-- =============================================================================
-- 公共：修复授权树出现「0/1/2/3」等纯数字菜单名
-- 装备字典已公共删除，本脚本不再恢复/归拢该菜单
-- 可重复执行；执行后重新打开组织机构「授权」即可看到正确名称
-- =============================================================================

USE aspt;

-- 1) 按已知 menu_id / component / perms 恢复名称
UPDATE sys_menu
SET menu_name = '68分类维护', update_by = '1', update_time = NOW()
WHERE menu_id = 3431
   OR (menu_type = 'C' AND component = 'foundation/category68/index');

UPDATE sys_menu
SET menu_name = '物资分类', update_by = '1', update_time = NOW()
WHERE menu_id = 3442
   OR (menu_type = 'C' AND component = 'foundation/materialCategory/index');

UPDATE sys_menu
SET menu_name = '仓库维护', update_by = '1', update_time = NOW()
WHERE menu_id = 3447
   OR (menu_type = 'C' AND component = 'foundation/warehouse/index');

UPDATE sys_menu SET menu_name = '68分类新增', update_by = '1', update_time = NOW()
WHERE menu_id = 3432 OR (menu_type = 'F' AND perms = 'foundation:category68:add');
UPDATE sys_menu SET menu_name = '68分类修改', update_by = '1', update_time = NOW()
WHERE menu_id = 3433 OR (menu_type = 'F' AND perms = 'foundation:category68:edit');
UPDATE sys_menu SET menu_name = '68分类导出', update_by = '1', update_time = NOW()
WHERE menu_id = 3434 OR (menu_type = 'F' AND perms = 'foundation:category68:export');
UPDATE sys_menu SET menu_name = '68分类删除', update_by = '1', update_time = NOW()
WHERE menu_id = 3435 OR (menu_type = 'F' AND perms = 'foundation:category68:remove');

-- 2) 其余纯数字名称：优先用 remark，否则标为「未命名菜单(id)」便于排查
UPDATE sys_menu
SET menu_name = remark, update_by = '1', update_time = NOW()
WHERE menu_name REGEXP '^[0-9]+$'
  AND remark IS NOT NULL
  AND TRIM(remark) <> ''
  AND remark NOT REGEXP '^[0-9]+$';

UPDATE sys_menu
SET menu_name = CONCAT('未命名菜单(', menu_id, ')'), update_by = '1', update_time = NOW()
WHERE menu_name REGEXP '^[0-9]+$';

-- 核对（可选）
-- SELECT menu_id, parent_id, menu_name, menu_type, component, perms
-- FROM sys_menu
-- WHERE menu_name REGEXP '^[0-9]+$'
-- ORDER BY parent_id, order_num, menu_id;
