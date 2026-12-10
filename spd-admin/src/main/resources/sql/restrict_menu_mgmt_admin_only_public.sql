-- =============================================================================
-- 公共：菜单管理仅平台超管（admin）可见，不对机构开放
-- 覆盖页面 102 及按钮 1012–1015（及同 perms/component 残留）
-- 可重复执行；执行后机构管理员重新登录侧栏即消失
-- =============================================================================

UPDATE sys_menu
SET is_platform = '1',
    default_open_to_customer = '0',
    update_by = '1',
    update_time = NOW(),
    remark = CASE
      WHEN remark IS NULL OR remark = '' THEN '仅平台超管；不对机构开放'
      WHEN remark LIKE '%仅平台超管%' THEN remark
      ELSE CONCAT(remark, '；仅平台超管；不对机构开放')
    END
WHERE menu_id IN (102, 1012, 1013, 1014, 1015)
   OR IFNULL(perms, '') LIKE 'system:menu:%'
   OR component = 'system/menu/index';

DELETE FROM hc_customer_menu
WHERE menu_id IN (
  SELECT menu_id FROM (
    SELECT menu_id FROM sys_menu
    WHERE menu_id IN (102, 1012, 1013, 1014, 1015)
       OR IFNULL(perms, '') LIKE 'system:menu:%'
       OR component = 'system/menu/index'
  ) x
);

DELETE FROM sys_role_menu
WHERE menu_id IN (
  SELECT menu_id FROM (
    SELECT menu_id FROM sys_menu
    WHERE menu_id IN (102, 1012, 1013, 1014, 1015)
       OR IFNULL(perms, '') LIKE 'system:menu:%'
       OR component = 'system/menu/index'
  ) x
);

DELETE FROM sys_user_menu
WHERE menu_id IN (
  SELECT menu_id FROM (
    SELECT menu_id FROM sys_menu
    WHERE menu_id IN (102, 1012, 1013, 1014, 1015)
       OR IFNULL(perms, '') LIKE 'system:menu:%'
       OR component = 'system/menu/index'
  ) x
);

DELETE FROM sys_post_menu
WHERE menu_id IN (
  SELECT menu_id FROM (
    SELECT menu_id FROM sys_menu
    WHERE menu_id IN (102, 1012, 1013, 1014, 1015)
       OR IFNULL(perms, '') LIKE 'system:menu:%'
       OR component = 'system/menu/index'
  ) x
);
