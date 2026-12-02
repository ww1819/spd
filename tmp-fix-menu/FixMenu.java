import java.sql.*;
public class FixMenu {
  public static void main(String[] a) throws Exception {
    Class.forName("com.mysql.cj.jdbc.Driver");
    String url = a[0];
    String user = a[1];
    String pass = a[2];
    try (Connection c = DriverManager.getConnection(url, user, pass); Statement s = c.createStatement()) {
      int n1 = s.executeUpdate("UPDATE sys_menu SET path='purchaseContract', component='caigou/contract/index', update_time=NOW() WHERE menu_id=3994");
      int n2 = s.executeUpdate("UPDATE sys_menu SET path='purchaseContractAudit', component='caigou/contract/audit/index', update_time=NOW() WHERE menu_id=3995");
      try (ResultSet rs = s.executeQuery("SELECT menu_id, menu_name, path, component FROM sys_menu WHERE menu_id IN (3993,3994,3995) ORDER BY menu_id")) {
        while (rs.next()) {
          System.out.println(rs.getLong(1) + "|" + rs.getString(2) + "|" + rs.getString(3) + "|" + rs.getString(4));
        }
      }
      System.out.println("updated=" + n1 + "," + n2);
    }
  }
}
