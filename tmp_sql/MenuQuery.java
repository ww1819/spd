import java.sql.*;

public class MenuQuery {
  public static void main(String[] a) throws Exception {
    Class.forName("com.mysql.cj.jdbc.Driver");
    Connection c = DriverManager.getConnection(
      "jdbc:mysql://rm-bp1tov1b3948fc5inbo.mysql.rds.aliyuncs.com:3306/aspt?useSSL=true&serverTimezone=GMT%2B8",
      "spd", "Spd@456ww");
    Statement s = c.createStatement();
    ResultSet rs = s.executeQuery(
      "SELECT menu_id, menu_name, parent_id, path, component, perms, menu_type, visible, status FROM sys_menu WHERE menu_name LIKE '%全院入库%' OR menu_name LIKE '%全院出库%' OR menu_name LIKE '%入库统计%' OR menu_name LIKE '%出库统计%'");
    while (rs.next()) {
      System.out.println(rs.getLong(1)+"|"+rs.getString(2)+"|"+rs.getLong(3)+"|"+rs.getString(4)+"|"+rs.getString(5)+"|"+rs.getString(6)+"|"+rs.getString(7)+"|"+rs.getString(8)+"|"+rs.getString(9));
    }
    System.out.println("---DC---");
    rs = s.executeQuery(
      "SELECT m.menu_id, m.menu_name, m.parent_id, m.path, m.component FROM sys_menu m WHERE m.menu_name LIKE '%数据中心%' OR m.parent_id IN (SELECT menu_id FROM sys_menu WHERE menu_name LIKE '%数据中心%') OR m.parent_id IN (SELECT menu_id FROM sys_menu WHERE parent_id IN (SELECT menu_id FROM sys_menu WHERE menu_name LIKE '%数据中心%')) ORDER BY m.parent_id, m.order_num LIMIT 120");
    while (rs.next()) {
      System.out.println(rs.getLong(1)+"|"+rs.getString(2)+"|"+rs.getLong(3)+"|"+rs.getString(4)+"|"+rs.getString(5));
    }
    c.close();
  }
}
