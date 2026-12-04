-- 系统监控：数据结构补全（不停服手工触发）
-- 权限：monitor:sqlinit:run；页面 component=monitor/sqlInit/index

INSERT INTO sys_menu (
  menu_name, parent_id, order_num, path, component, query, is_frame, is_cache, menu_type, visible, status, perms, icon,
  create_by, create_time, update_by, update_time, remark, default_open_to_customer
)
SELECT
  '数据结构补全',
  (SELECT menu_id FROM sys_menu WHERE menu_type = 'M' AND (path = 'monitor' OR menu_name = '系统监控') ORDER BY menu_id LIMIT 1),
  90,
  'sqlInit',
  'monitor/sqlInit/index',
  '',
  1, 0, 'C', '0', '0', 'monitor:sqlinit:run', 'documentation',
  'admin', NOW(), '', NULL, '不停服执行 material 结构补全 /monitor/sqlInit',
  '0'
FROM DUAL
WHERE EXISTS (
  SELECT 1 FROM sys_menu WHERE menu_type = 'M' AND (path = 'monitor' OR menu_name = '系统监控')
)
AND NOT EXISTS (
  SELECT 1 FROM sys_menu WHERE menu_type = 'C' AND component = 'monitor/sqlInit/index'
);
/

INSERT INTO sys_menu (
  menu_name, parent_id, order_num, path, component, query, is_frame, is_cache, menu_type, visible, status, perms, icon,
  create_by, create_time, update_by, update_time, remark, default_open_to_customer
)
SELECT
  '执行结构补全',
  (SELECT menu_id FROM sys_menu WHERE component = 'monitor/sqlInit/index' AND menu_type = 'C' ORDER BY menu_id LIMIT 1),
  1,
  '',
  '',
  '',
  1, 0, 'F', '0', '0', 'monitor:sqlinit:run', '#',
  'admin', NOW(), '', NULL, '',
  '0'
FROM DUAL
WHERE EXISTS (
  SELECT 1 FROM sys_menu WHERE component = 'monitor/sqlInit/index' AND menu_type = 'C'
)
AND NOT EXISTS (
  SELECT 1 FROM sys_menu WHERE perms = 'monitor:sqlinit:run' AND menu_type = 'F'
);
/
