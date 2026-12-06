import java.sql.*;
public class Menu1514 {
  public static void main(String[] a) throws Exception {
    Class.forName("com.mysql.cj.jdbc.Driver");
    Connection c = DriverManager.getConnection(
      "jdbc:mysql://rm-bp1tov1b3948fc5inbo.mysql.rds.aliyuncs.com:3306/aspt?useSSL=true&serverTimezone=GMT%2B8",
      "spd", "Spd@456ww");
    ResultSet rs = c.createStatement().executeQuery(
      "SELECT menu_id, menu_name, parent_id, path, component, menu_type, perms FROM sys_menu WHERE menu_id=1514 OR menu_name LIKE '%耗材领用收入同比%' OR menu_name LIKE '%科室年度领用%' OR component LIKE '%yoy%' OR component LIKE '%领用收入%' OR path LIKE '%yoy%' OR path LIKE '%consumeIncome%'");
    while (rs.next()) System.out.println(rs.getLong(1)+"|"+rs.getString(2)+"|"+rs.getLong(3)+"|"+rs.getString(4)+"|"+rs.getString(5)+"|"+rs.getString(6)+"|"+rs.getString(7));
    c.close();
  }
}