-- =============================================================================
-- 生产重跑：删除设备相关多余菜单（库还原后侧栏又出现时执行）
-- 务必在 MySQL 的 aspt 库执行（不要选中 sys 库；不要用 SQL Server HISSVR）
-- 表名已加 aspt. 前缀，避免当前库是 sys 时变成 sys.sys_role_menu
-- MySQL 8+；执行后重新登录
-- =============================================================================

USE aspt;

-- ---------- 1) 授权清理 ----------
DELETE FROM aspt.sys_role_menu
WHERE menu_id IN (
  SELECT menu_id FROM (
    WITH RECURSIVE t AS (
      SELECT menu_id FROM aspt.sys_menu
      WHERE menu_id IN (1330,1331,1342,1332,1333,1472,1313,1346,1397,1404,1405,1329,1434,1411)
      UNION ALL
      SELECT m.menu_id FROM aspt.sys_menu m JOIN t ON m.parent_id = t.menu_id
    )
    SELECT menu_id FROM t
  ) x
);

DELETE FROM aspt.sys_user_menu
WHERE menu_id IN (
  SELECT menu_id FROM (
    WITH RECURSIVE t AS (
      SELECT menu_id FROM aspt.sys_menu
      WHERE menu_id IN (1330,1331,1342,1332,1333,1472,1313,1346,1397,1404,1405,1329,1434,1411)
      UNION ALL
      SELECT m.menu_id FROM aspt.sys_menu m JOIN t ON m.parent_id = t.menu_id
    )
    SELECT menu_id FROM t
  ) x
);

DELETE FROM aspt.sys_post_menu
WHERE menu_id IN (
  SELECT menu_id FROM (
    WITH RECURSIVE t AS (
      SELECT menu_id FROM aspt.sys_menu
      WHERE menu_id IN (1330,1331,1342,1332,1333,1472,1313,1346,1397,1404,1405,1329,1434,1411)
      UNION ALL
      SELECT m.menu_id FROM aspt.sys_menu m JOIN t ON m.parent_id = t.menu_id
    )
    SELECT menu_id FROM t
  ) x
);

DELETE FROM aspt.hc_customer_menu
WHERE menu_id IN (
  SELECT menu_id FROM (
    WITH RECURSIVE t AS (
      SELECT menu_id FROM aspt.sys_menu
      WHERE menu_id IN (1330,1331,1342,1332,1333,1472,1313,1346,1397,1404,1405,1329,1434,1411)
      UNION ALL
      SELECT m.menu_id FROM aspt.sys_menu m JOIN t ON m.parent_id = t.menu_id
    )
    SELECT menu_id FROM t
  ) x
);

-- ---------- 2) 删菜单：先深后浅 ----------

-- 维修管理
DELETE FROM aspt.sys_menu WHERE menu_id IN (
  1379,1380,1381,1382,1369,1370,1371,1372,1373,1374,1375,1376,
  1377,1378,1383,1384,1385,1386,1387,1388,1389,1390,1391,1392,1393
);
DELETE FROM aspt.sys_menu WHERE menu_id IN (1326,1366,1367,1368);
DELETE FROM aspt.sys_menu WHERE menu_id = 1330;

-- 保养/配件/质量/运维/效益分析
DELETE FROM aspt.sys_menu WHERE menu_id IN (
  1354,1355,1356,1357,1358,1359,1360,1361,1362,1363,1364,1365,
  1443,1444,1445,1446,1447,1448,1449,1450,1451,1452,1453,1454,1455,
  1456,1457,1458,1459,1460,1461,1462,1463,1464,1465,1466,1467,1468,1469,1470,1471,
  1476,1477,1478,1479,1480,1481,1482,1483,1484,1485,1486,1487,1488,1489
);
DELETE FROM aspt.sys_menu WHERE menu_id IN (
  1327,1353,1348,1349,1350,1351,1352,
  1437,1438,1439,1440,1441,1442,1473,1474,1475,
  1490,1491,1492,1493,1494,1495,1496,1497,1498,1499
);
DELETE FROM aspt.sys_menu WHERE menu_id IN (1331,1342,1332,1333,1472);

-- 设备管理下：只留资产管理(1285)
DELETE FROM aspt.sys_menu WHERE menu_id IN (
  1334,1335,1336,1337,1338,1339,1340,1341,1293,1294,1430,
  1319,1320,1321,1394,1395,1396,1398,1399,1400,1401,1402,1403,
  1412,1413,1414,1415,1416,1417,1418,1419,1420,1421,1422,1423,1424,1425,1426,1427,1428,1429,
  1435,1436
);
DELETE FROM aspt.sys_menu WHERE menu_id IN (1313,1346,1397,1404,1405,1329,1434,1411);

-- 基础资料：装备字典（1347/3436 及按钮）
DELETE FROM aspt.sys_role_menu WHERE menu_id IN (1347,3436,3437,3438,3439,3440,3441)
   OR menu_id IN (SELECT menu_id FROM (SELECT menu_id FROM aspt.sys_menu WHERE component = 'foundation/equipmentDict/index' OR IFNULL(perms,'') LIKE 'foundation:equipmentDict:%' OR menu_name LIKE '%装备字典%') x);
DELETE FROM aspt.sys_user_menu WHERE menu_id IN (1347,3436,3437,3438,3439,3440,3441)
   OR menu_id IN (SELECT menu_id FROM (SELECT menu_id FROM aspt.sys_menu WHERE component = 'foundation/equipmentDict/index' OR IFNULL(perms,'') LIKE 'foundation:equipmentDict:%' OR menu_name LIKE '%装备字典%') x);
DELETE FROM aspt.sys_post_menu WHERE menu_id IN (1347,3436,3437,3438,3439,3440,3441)
   OR menu_id IN (SELECT menu_id FROM (SELECT menu_id FROM aspt.sys_menu WHERE component = 'foundation/equipmentDict/index' OR IFNULL(perms,'') LIKE 'foundation:equipmentDict:%' OR menu_name LIKE '%装备字典%') x);
DELETE FROM aspt.hc_customer_menu WHERE menu_id IN (1347,3436,3437,3438,3439,3440,3441)
   OR menu_id IN (SELECT menu_id FROM (SELECT menu_id FROM aspt.sys_menu WHERE component = 'foundation/equipmentDict/index' OR IFNULL(perms,'') LIKE 'foundation:equipmentDict:%' OR menu_name LIKE '%装备字典%') x);
DELETE FROM aspt.sys_menu WHERE menu_id IN (1347,3436,3437,3438,3439,3440,3441)
   OR component = 'foundation/equipmentDict/index'
   OR IFNULL(perms,'') LIKE 'foundation:equipmentDict:%'
   OR menu_name LIKE '%装备字典%';

-- ---------- 3) 核对 ----------
-- SELECT menu_id, menu_name FROM aspt.sys_menu
-- WHERE menu_id IN (1330,1331,1342,1332,1333,1472,1313,1346,1397,1404,1405,1329,1434,1411,1347,3436);
-- SELECT menu_id, menu_name, parent_id FROM aspt.sys_menu WHERE menu_id=1295 OR parent_id=1295;
-- SELECT menu_id, menu_name FROM aspt.sys_menu WHERE menu_name LIKE '%装备字典%' OR component = 'foundation/equipmentDict/index';
