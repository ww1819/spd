import java.sql.*;

public class QueryMenuSa {
  public static void main(String[] args) throws Exception {
    Class.forName("com.mysql.cj.jdbc.Driver");
    try (Connection c = DriverManager.getConnection(
        "jdbc:mysql://rm-bp1tov1b3948fc5inbo.mysql.rds.aliyuncs.com:3306/aspt?useSSL=true&serverTimezone=GMT%2B8",
        "spd", "Spd@456ww");
         Statement st = c.createStatement();
         ResultSet rs = st.executeQuery(
             "SELECT menu_id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms "
                 + "FROM sys_menu WHERE menu_id IN (1500,1501,1503,1504,1505,1506,1514) "
                 + "OR menu_name LIKE '%科室领用%' OR menu_name LIKE '%分类汇总%' OR menu_name LIKE '%分类结存%' "
                 + "ORDER BY menu_id")) {
      while (rs.next()) {
        System.out.println(
            rs.getLong(1) + " | " + rs.getString(2) + " | parent=" + rs.getLong(3)
                + " | path=" + rs.getString(5) + " | component=" + rs.getString(6)
                + " | type=" + rs.getString(7) + " | perms=" + rs.getString(10));
      }
    }
  }
}
