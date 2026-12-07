import java.sql.*;

public class QueryMenuIds {
  public static void main(String[] a) throws Exception {
    Class.forName("com.mysql.cj.jdbc.Driver");
    Connection c = DriverManager.getConnection(
        "jdbc:mysql://rm-bp1tov1b3948fc5inbo.mysql.rds.aliyuncs.com:3306/aspt?useSSL=true&serverTimezone=GMT%2B8",
        "spd", "Spd@456ww");
    Statement s = c.createStatement();
    ResultSet rs = s.executeQuery(
        "SELECT menu_id, menu_name, parent_id, order_num, path, component, menu_type, icon "
            + "FROM sys_menu WHERE parent_id=1253 OR menu_id=1253 ORDER BY order_num, menu_id");
    System.out.println("---1253 children---");
    while (rs.next()) {
      System.out.println(rs.getLong(1) + "|" + rs.getString(2) + "|p=" + rs.getLong(3)
          + "|o=" + rs.getInt(4) + "|path=" + rs.getString(5) + "|comp=" + rs.getString(6)
          + "|t=" + rs.getString(7) + "|icon=" + rs.getString(8));
    }
    rs = s.executeQuery("SELECT MAX(menu_id) FROM sys_menu");
    rs.next();
    System.out.println("MAX menu_id=" + rs.getLong(1));
    rs = s.executeQuery(
        "SELECT menu_id FROM sys_menu WHERE menu_id BETWEEN 3895 AND 3920 ORDER BY menu_id");
    System.out.print("used 3895-3920: ");
    while (rs.next()) System.out.print(rs.getLong(1) + " ");
    System.out.println();
    // sample role/customer grants for 1065 / 2201
    rs = s.executeQuery("SELECT COUNT(*) FROM sys_role_menu WHERE menu_id IN (1065,2201,2207,1253)");
    rs.next();
    System.out.println("role_menu rows for sample=" + rs.getLong(1));
    rs = s.executeQuery("SELECT COUNT(DISTINCT tenant_id) FROM hc_customer_menu WHERE menu_id IN (1065,2201,1253)");
    rs.next();
    System.out.println("hc_customer_menu tenants=" + rs.getLong(1));
    c.close();
  }
}
