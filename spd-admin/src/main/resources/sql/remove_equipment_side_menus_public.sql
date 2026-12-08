-- 公共：删除设备侧栏多余一级模块整枝（全部用户/全部租户）
-- 根菜单：保养管理(1331)、配件管理(1342)、质量管理(1332)、设备运维(1333)、效益分析(1472)
-- 不含「设备管理」(1295)、不含已删的「维修管理」(1330)

-- 授权清理
DELETE FROM sys_role_menu
WHERE menu_id IN (
  SELECT menu_id FROM (
    WITH RECURSIVE t AS (
      SELECT menu_id FROM sys_menu WHERE menu_id IN (1331, 1342, 1332, 1333, 1472)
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
      SELECT menu_id FROM sys_menu WHERE menu_id IN (1331, 1342, 1332, 1333, 1472)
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
      SELECT menu_id FROM sys_menu WHERE menu_id IN (1331, 1342, 1332, 1333, 1472)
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
      SELECT menu_id FROM sys_menu WHERE menu_id IN (1331, 1342, 1332, 1333, 1472)
      UNION ALL
      SELECT m.menu_id FROM sys_menu m JOIN t ON m.parent_id = t.menu_id
    )
    SELECT menu_id FROM t
  ) x
);

-- L2 叶子
DELETE FROM sys_menu WHERE menu_id IN (
  -- 保养
  1354,1355,1356,1357,1358,1359,1360,1361,1362,1363,1364,1365,
  -- 质量
  1443,1444,1445,1446,1447,1448,1449,1450,1451,1452,1453,1454,1455,
  1456,1457,1458,1459,1460,1461,1462,1463,1464,1465,1466,1467,1468,1469,1470,1471,
  -- 设备运维
  1476,1477,1478,1479,1480,1481,1482,1483,1484,1485,1486,1487,1488,1489
);

-- L1
DELETE FROM sys_menu WHERE menu_id IN (
  -- 保养
  1327,1353,
  -- 配件
  1348,1349,1350,1351,1352,
  -- 质量
  1437,1438,1439,1440,1441,1442,
  -- 设备运维
  1473,1474,1475,
  -- 效益分析
  1490,1491,1492,1493,1494,1495,1496,1497,1498,1499
);

-- L0 根
DELETE FROM sys_menu WHERE menu_id IN (1331, 1342, 1332, 1333, 1472);
