import java.sql.*;

public class UpdateInvoiceNames {
  public static void main(String[] a) throws Exception {
    Class.forName("com.mysql.cj.jdbc.Driver");
    Connection c = DriverManager.getConnection(
        "jdbc:mysql://rm-bp1tov1b3948fc5inbo.mysql.rds.aliyuncs.com:3306/aspt?useSSL=true&serverTimezone=GMT%2B8",
        "spd", "Spd@456ww");
    Statement s = c.createStatement();
    int n1 = s.executeUpdate(
        "UPDATE sys_menu SET menu_name='发票流转', update_by='1', update_time=NOW() "
            + "WHERE menu_id=2201 AND menu_name<>'发票流转'");
    int n2 = s.executeUpdate(
        "UPDATE sys_menu SET component='fp/init/index', update_by='1', update_time=NOW() "
            + "WHERE menu_id=2207 AND IFNULL(component,'')<>'fp/init/index'");
    System.out.println("rename 2201 rows=" + n1 + ", component 2207 rows=" + n2);
    ResultSet rs = s.executeQuery(
        "SELECT menu_id, menu_name, parent_id, path, component FROM sys_menu WHERE menu_id IN (2201,2207,4044)");
    while (rs.next()) {
      System.out.println(rs.getLong(1) + "|" + rs.getString(2) + "|p=" + rs.getLong(3)
          + "|path=" + rs.getString(4) + "|comp=" + rs.getString(5));
    }
    c.close();
  }
}
