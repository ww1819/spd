import java.sql.*;

public class UpdateFinanceMenuGroups {
  public static void main(String[] a) throws Exception {
    Class.forName("com.mysql.cj.jdbc.Driver");
    Connection c = DriverManager.getConnection(
        "jdbc:mysql://rm-bp1tov1b3948fc5inbo.mysql.rds.aliyuncs.com:3306/aspt?useSSL=true&serverTimezone=GMT%2B8",
        "spd", "Spd@456ww");
    c.setAutoCommit(false);
    Statement s = c.createStatement();
    try {
      // 1) 新建目录：结算管理、发票管理
      s.executeUpdate(
          "INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark) "
              + "SELECT 4043, '结算管理', 1065, 2, 'settlementMgmt', NULL, NULL, 1, 0, 'M', '0', '0', '', 'money', '1', NOW(), '1', NOW(), '财务管理二级目录-结算管理' "
              + "FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=4043)");
      s.executeUpdate(
          "INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark) "
              + "SELECT 4044, '发票管理', 1065, 3, 'invoiceMgmt', NULL, NULL, 1, 0, 'M', '0', '0', '', 'form', '1', NOW(), '1', NOW(), '财务管理二级目录-发票管理' "
              + "FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=4044)");

      // 2) 月结管理排第一
      s.executeUpdate("UPDATE sys_menu SET order_num=1, update_by='1', update_time=NOW() WHERE menu_id=1253");

      // 3) 结算相关叶子挂到结算管理
      s.executeUpdate("UPDATE sys_menu SET parent_id=4043, order_num=1, update_by='1', update_time=NOW() WHERE menu_id=1547"); // 结算申请
      s.executeUpdate("UPDATE sys_menu SET parent_id=4043, order_num=2, update_by='1', update_time=NOW() WHERE menu_id=1548"); // 结算审核
      s.executeUpdate("UPDATE sys_menu SET parent_id=4043, order_num=3, update_by='1', update_time=NOW() WHERE menu_id=2210"); // 仓库结算单
      s.executeUpdate("UPDATE sys_menu SET parent_id=4043, order_num=4, update_by='1', update_time=NOW() WHERE menu_id=2220"); // 供应商结算单
      s.executeUpdate("UPDATE sys_menu SET parent_id=4043, order_num=5, update_by='1', update_time=NOW() WHERE menu_id=3191"); // 财务结算汇总
      s.executeUpdate("UPDATE sys_menu SET parent_id=4043, order_num=6, update_by='1', update_time=NOW() WHERE menu_id=3193"); // 卫材入出库汇总

      // 4) 发票叶子挂到发票管理目录
      s.executeUpdate("UPDATE sys_menu SET parent_id=4044, order_num=1, update_by='1', update_time=NOW() WHERE menu_id=2207"); // 发票录入
      s.executeUpdate("UPDATE sys_menu SET parent_id=4044, order_num=2, update_by='1', update_time=NOW() WHERE menu_id=2201"); // 发票管理(页面)

      // 5) 授权：有任一子菜单的租户/用户/角色，补新目录
      s.executeUpdate(
          "INSERT INTO hc_customer_menu (tenant_id, menu_id, status, is_enabled, create_by, create_time) "
              + "SELECT DISTINCT h.tenant_id, t.menu_id, '0', '1', 'admin', NOW() "
              + "FROM hc_customer_menu h "
              + "CROSS JOIN (SELECT 4043 AS menu_id UNION ALL SELECT 4044) t "
              + "WHERE h.menu_id IN (1065,1253,1547,1548,2201,2207,2210,2220,3191,3193) "
              + "AND NOT EXISTS (SELECT 1 FROM hc_customer_menu x WHERE x.tenant_id=h.tenant_id AND x.menu_id=t.menu_id)");

      s.executeUpdate(
          "INSERT IGNORE INTO sys_user_menu (user_id, menu_id, tenant_id) "
              + "SELECT DISTINCT um.user_id, t.menu_id, um.tenant_id "
              + "FROM sys_user_menu um "
              + "CROSS JOIN (SELECT 4043 AS menu_id UNION ALL SELECT 4044) t "
              + "WHERE um.menu_id IN (1065,1253,1547,1548,2201,2207,2210,2220,3191,3193)");

      s.executeUpdate(
          "INSERT IGNORE INTO sys_role_menu (role_id, menu_id) "
              + "SELECT DISTINCT rm.role_id, t.menu_id "
              + "FROM sys_role_menu rm "
              + "CROSS JOIN (SELECT 4043 AS menu_id UNION ALL SELECT 4044) t "
              + "WHERE rm.menu_id IN (1065,1253,1547,1548,2201,2207,2210,2220,3191,3193)");

      c.commit();
      System.out.println("OK committed");

      ResultSet rs = s.executeQuery(
          "SELECT m.menu_id, m.menu_name, m.parent_id, m.order_num, m.path, m.menu_type, p.menu_name parent_name "
              + "FROM sys_menu m LEFT JOIN sys_menu p ON p.menu_id=m.parent_id "
              + "WHERE m.menu_id IN (1065,1253,4043,4044) OR m.parent_id IN (1065,1253,4043,4044) "
              + "ORDER BY CASE WHEN m.menu_id=1065 THEN 0 WHEN m.parent_id=1065 THEN 1 ELSE 2 END, "
              + "m.parent_id, m.order_num, m.menu_id");
      while (rs.next()) {
        System.out.println(rs.getLong(1) + "|" + rs.getString(2)
            + "|parent=" + rs.getLong(3) + "(" + rs.getString(7) + ")"
            + "|order=" + rs.getInt(4) + "|path=" + rs.getString(5) + "|type=" + rs.getString(6));
      }
    } catch (Exception e) {
      c.rollback();
      throw e;
    } finally {
      c.close();
    }
  }
}
