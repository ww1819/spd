-- 修正合同菜单 path，避免短路径 contract 导致前端路由异常
UPDATE sys_menu
SET path = 'purchaseContract',
    component = 'caigou/contract/index',
    update_by = '1',
    update_time = NOW()
WHERE menu_id = 3994;

UPDATE sys_menu
SET path = 'purchaseContractAudit',
    component = 'caigou/contract/audit/index',
    update_by = '1',
    update_time = NOW()
WHERE menu_id = 3995;
