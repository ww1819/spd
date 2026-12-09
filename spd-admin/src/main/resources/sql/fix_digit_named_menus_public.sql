-- =============================================================================
-- 公共：修复授权树出现「0/1/2/3」等纯数字菜单名，并归正装备字典父子关系
-- 可重复执行；执行后重新打开组织机构「授权」即可看到正确名称与归类
-- =============================================================================

USE aspt;

-- 1) 按已知 menu_id / component / perms 恢复名称
UPDATE sys_menu
SET menu_name = '68分类维护', update_by = '1', update_time = NOW()
WHERE menu_id = 3431
   OR (menu_type = 'C' AND component = 'foundation/category68/index');

UPDATE sys_menu
SET menu_name = '装备字典', update_by = '1', update_time = NOW()
WHERE menu_id = 3436
   OR (menu_type = 'C' AND component = 'foundation/equipmentDict/index');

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

UPDATE sys_menu SET menu_name = '装备字典新增', update_by = '1', update_time = NOW()
WHERE menu_id = 3437 OR (menu_type = 'F' AND perms = 'foundation:equipmentDict:add');
UPDATE sys_menu SET menu_name = '装备字典修改', update_by = '1', update_time = NOW()
WHERE menu_id = 3438 OR (menu_type = 'F' AND perms = 'foundation:equipmentDict:edit');
UPDATE sys_menu SET menu_name = '装备字典导出', update_by = '1', update_time = NOW()
WHERE menu_id = 3439 OR (menu_type = 'F' AND perms = 'foundation:equipmentDict:export');
UPDATE sys_menu SET menu_name = '装备字典导入', update_by = '1', update_time = NOW()
WHERE menu_id = 3440 OR (menu_type = 'F' AND perms = 'foundation:equipmentDict:import');
UPDATE sys_menu SET menu_name = '装备字典删除', update_by = '1', update_time = NOW()
WHERE menu_id = 3441 OR (menu_type = 'F' AND perms = 'foundation:equipmentDict:remove');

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

-- 3) 装备字典按钮挂回「装备字典」页面；页面挂回「基础资料」
SET @eq_dict_menu := (
  SELECT menu_id FROM sys_menu
  WHERE menu_type = 'C' AND component = 'foundation/equipmentDict/index'
  ORDER BY menu_id DESC LIMIT 1
);
SET @foundation_root := (
  SELECT m.menu_id FROM sys_menu m
  WHERE m.menu_type = 'M' AND (m.path = 'foundation' OR m.menu_name = '基础资料')
  ORDER BY CASE WHEN m.parent_id = 0 THEN 0 ELSE 1 END, m.menu_id
  LIMIT 1
);
SET @foundation_biz := (
  SELECT m.menu_id FROM sys_menu m
  WHERE m.menu_type = 'M' AND (m.menu_id = 3953 OR m.menu_name = '基础资料' OR m.path = 'foundationBiz')
    AND (@foundation_root IS NULL OR m.parent_id = @foundation_root OR m.menu_id = @foundation_root)
  ORDER BY CASE WHEN m.menu_id = 3953 THEN 0 ELSE 1 END, m.menu_id
  LIMIT 1
);

UPDATE sys_menu
SET parent_id = COALESCE(@foundation_biz, @foundation_root, parent_id),
    update_by = '1',
    update_time = NOW()
WHERE @eq_dict_menu IS NOT NULL
  AND menu_id = @eq_dict_menu
  AND COALESCE(@foundation_biz, @foundation_root) IS NOT NULL;

UPDATE sys_menu
SET parent_id = @eq_dict_menu,
    update_by = '1',
    update_time = NOW()
WHERE @eq_dict_menu IS NOT NULL
  AND menu_type = 'F'
  AND perms LIKE 'foundation:equipmentDict:%';

-- 核对（可选）
-- SELECT menu_id, parent_id, menu_name, menu_type, component, perms
-- FROM sys_menu
-- WHERE menu_name REGEXP '^[0-9]+$'
--    OR menu_name LIKE '%装备字典%'
--    OR component = 'foundation/equipmentDict/index'
--    OR perms LIKE 'foundation:equipmentDict:%'
-- ORDER BY parent_id, order_num, menu_id;
