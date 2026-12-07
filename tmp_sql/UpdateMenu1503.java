import java.sql.*;

public class UpdateMenu1503 {
  public static void main(String[] args) throws Exception {
    Class.forName("com.mysql.cj.jdbc.Driver");
    try (Connection c = DriverManager.getConnection(
        "jdbc:mysql://rm-bp1tov1b3948fc5inbo.mysql.rds.aliyuncs.com:3306/aspt?useSSL=true&serverTimezone=GMT%2B8",
        "spd", "Spd@456ww");
         Statement st = c.createStatement()) {
      int n = st.executeUpdate(
          "UPDATE sys_menu SET menu_name='供应商考核汇总查询', menu_type='C', path='supplierAssessment', "
              + "component='datacenter/supplierAssessment/index', is_frame=1, is_cache=0, "
              + "perms='datacenter:supplierAssessment:list', update_by='1', update_time=NOW() "
              + "WHERE menu_id=1503");
      System.out.println("updated rows=" + n);
      try (ResultSet rs = st.executeQuery(
          "SELECT menu_id, menu_name, path, component, menu_type, perms FROM sys_menu WHERE menu_id=1503")) {
        while (rs.next()) {
          System.out.println(rs.getLong(1) + "|" + rs.getString(2) + "|" + rs.getString(3)
              + "|" + rs.getString(4) + "|" + rs.getString(5) + "|" + rs.getString(6));
        }
      }
    }
  }
}
