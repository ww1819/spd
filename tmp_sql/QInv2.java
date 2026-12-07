import java.sql.*;

public class QInv2 {
  public static void main(String[] a) throws Exception {
    Class.forName("com.mysql.cj.jdbc.Driver");
    Connection c = DriverManager.getConnection(
        "jdbc:mysql://rm-bp1tov1b3948fc5inbo.mysql.rds.aliyuncs.com:3306/aspt?useSSL=true&serverTimezone=GMT%2B8",
        "spd", "Spd@456ww");
    Statement s = c.createStatement();
    ResultSet rs = s.executeQuery(
        "SELECT menu_id, menu_name, parent_id, path, component, menu_type FROM sys_menu "
            + "WHERE menu_id IN (2201,2207,4044) OR menu_name LIKE '%发票%' OR menu_name LIKE '%到货验收%' "
            + "ORDER BY menu_id");
    while (rs.next()) {
      System.out.println(rs.getLong(1) + "|" + rs.getString(2) + "|p=" + rs.getLong(3)
          + "|path=" + rs.getString(4) + "|comp=" + rs.getString(5) + "|t=" + rs.getString(6));
    }
    c.close();
  }
}
