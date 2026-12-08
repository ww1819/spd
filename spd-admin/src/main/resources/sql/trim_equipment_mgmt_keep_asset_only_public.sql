-- 公共：设备管理(1295)下仅保留「资产管理」(1285)整枝
-- 移除：采购管理、公用设备管理、资产转移管理、资产折旧设置、资产转仓库、设备报废管理、资产盘点、资产报表 及全部子孙
-- 影响：全部租户 / 全部用户

DELETE FROM sys_role_menu
WHERE menu_id IN (
  SELECT menu_id FROM (
    WITH RECURSIVE t AS (
      SELECT menu_id FROM sys_menu WHERE menu_id IN (1313,1346,1397,1404,1405,1329,1434,1411)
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
      SELECT menu_id FROM sys_menu WHERE menu_id IN (1313,1346,1397,1404,1405,1329,1434,1411)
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
      SELECT menu_id FROM sys_menu WHERE menu_id IN (1313,1346,1397,1404,1405,1329,1434,1411)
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
      SELECT menu_id FROM sys_menu WHERE menu_id IN (1313,1346,1397,1404,1405,1329,1434,1411)
      UNION ALL
      SELECT m.menu_id FROM sys_menu m JOIN t ON m.parent_id = t.menu_id
    )
    SELECT menu_id FROM t
  ) x
);

-- 先删 L1 叶子，再删 L0 分组目录
DELETE FROM sys_menu WHERE menu_id IN (
  1334,1335,1336,1337,1338,1339,1340,1341,
  1293,1294,1430,
  1319,1320,1321,1394,1395,1396,
  1398,1399,1400,1401,1402,1403,
  1412,1413,1414,1415,1416,1417,1418,1419,1420,1421,1422,1423,1424,1425,1426,1427,1428,1429,
  1435,1436
);

DELETE FROM sys_menu WHERE menu_id IN (1313,1346,1397,1404,1405,1329,1434,1411);
