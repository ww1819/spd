# -*- coding: utf-8 -*-
import pymysql

conn = pymysql.connect(
    host="rm-bp1tov1b3948fc5inbo.mysql.rds.aliyuncs.com",
    port=3306,
    user="spd",
    password="Spd@456ww",
    database="aspt",
    charset="utf8mb4",
)
cur = conn.cursor()
cur.execute(
    """
    SELECT menu_id, menu_name, parent_id, path, component, perms, menu_type, visible, status
    FROM sys_menu
    WHERE menu_name LIKE %s
       OR menu_name LIKE %s
       OR menu_name LIKE %s
       OR menu_name LIKE %s
       OR IFNULL(component,'') LIKE %s
       OR IFNULL(component,'') LIKE %s
       OR IFNULL(path,'') LIKE %s
    """,
    (
        "%全院入库%",
        "%全院出库%",
        "%入库统计%",
        "%出库统计%",
        "%inbound%",
        "%hospitalIn%",
        "%inbound%",
    ),
)
rows = cur.fetchall()
print("MATCHES:", len(rows))
for r in rows:
    print(r)

cur.execute(
    """
    SELECT menu_id, menu_name, parent_id, path, component
    FROM sys_menu
    WHERE menu_name LIKE %s
       OR parent_id IN (SELECT menu_id FROM sys_menu WHERE menu_name LIKE %s)
    ORDER BY parent_id, order_num
    LIMIT 100
    """,
    ("%数据中心%", "%数据中心%"),
)
print("---DATACENTER---")
for r in cur.fetchall():
    print(r)

conn.close()
