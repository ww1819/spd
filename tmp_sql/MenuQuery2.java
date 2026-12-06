import java.sql.*;
public class MenuQuery2 {
  public static void main(String[] a) throws Exception {
    Class.forName("com.mysql.cj.jdbc.Driver");
    Connection c = DriverManager.getConnection(
      "jdbc:mysql://rm-bp1tov1b3948fc5inbo.mysql.rds.aliyuncs.com:3306/aspt?useSSL=true&serverTimezone=GMT%2B8",
      "spd", "Spd@456ww");
    Statement s = c.createStatement();
    ResultSet rs = s.executeQuery(
      "SELECT menu_id, menu_name, parent_id, path, component, menu_type, is_frame, is_cache FROM sys_menu WHERE menu_id IN (1503,1504,1505,1506,1514,1522,1523) OR parent_id IN (1503,1504,1505,1506)");
    while (rs.next()) {
      System.out.println(rs.getLong(1)+"|"+rs.getString(2)+"|"+rs.getLong(3)+"|"+rs.getString(4)+"|"+rs.getString(5)+"|"+rs.getString(6)+"|"+rs.getString(7)+"|"+rs.getString(8));
    }
    System.out.println("---SAMPLE C---");
    rs = s.executeQuery("SELECT menu_id, menu_name, path, component, menu_type FROM sys_menu WHERE menu_type='C' AND component IS NOT NULL AND component<>'' AND (component LIKE 'warehouse/%' OR component LIKE 'datacenter/%' OR component LIKE 'yj/%') LIMIT 30");
    while (rs.next()) {
      System.out.println(rs.getLong(1)+"|"+rs.getString(2)+"|"+rs.getString(3)+"|"+rs.getString(4)+"|"+rs.getString(5));
    }
    c.close();
  }
}