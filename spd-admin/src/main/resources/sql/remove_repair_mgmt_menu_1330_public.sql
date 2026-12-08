-- 公共：删除「维修管理」整枝（menu_id=1330 及其全部子孙）
-- 影响：全部租户 / 全部用户（清理 sys_role_menu、sys_user_menu、sys_post_menu、hc_customer_menu、sys_menu）
-- 范围仅「维修管理」，不含保养/配件/质量/运维/效益分析

-- 授权清理（含子树）
DELETE FROM sys_role_menu
WHERE menu_id IN (
  SELECT menu_id FROM (
    WITH RECURSIVE t AS (
      SELECT menu_id FROM sys_menu WHERE menu_id = 1330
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
      SELECT menu_id FROM sys_menu WHERE menu_id = 1330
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
      SELECT menu_id FROM sys_menu WHERE menu_id = 1330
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
      SELECT menu_id FROM sys_menu WHERE menu_id = 1330
      UNION ALL
      SELECT m.menu_id FROM sys_menu m JOIN t ON m.parent_id = t.menu_id
    )
    SELECT menu_id FROM t
  ) x
);

-- 自底向上删菜单：先删叶子层，再删中层，最后删根
DELETE FROM sys_menu
WHERE menu_id IN (
  1379,1380,1381,1382,
  1369,1370,1371,1372,1373,1374,1375,1376,
  1377,1378,
  1383,1384,1385,1386,1387,1388,1389,1390,1391,1392,1393
);

DELETE FROM sys_menu WHERE menu_id IN (1326, 1366, 1367, 1368);

DELETE FROM sys_menu WHERE menu_id = 1330;
