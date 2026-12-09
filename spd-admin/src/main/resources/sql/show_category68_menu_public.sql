-- 公共：显示「68分类维护」（原资产分类 menu_id=1551）
-- 挂到基础资料 / 分类维护(3957)；原 status=1+visible=1 导致侧栏不可见

UPDATE sys_menu
SET menu_name = '68分类维护',
    parent_id = 3957,
    order_num = 7,
    path = 'category68',
    component = 'foundation/category68/index',
    menu_type = 'C',
    visible = '0',
    status = '0',
    update_by = '1',
    update_time = NOW()
WHERE menu_id = 1551
   OR (component = 'foundation/category68/index' AND menu_type = 'C');

UPDATE sys_menu
SET visible = '0',
    status = '0',
    update_by = '1',
    update_time = NOW()
WHERE parent_id = 1551 AND menu_type = 'F';
