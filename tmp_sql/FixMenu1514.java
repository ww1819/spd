import java.sql.*;
public class FixMenu1514 {
  public static void main(String[] a) throws Exception {
    Class.forName("com.mysql.cj.jdbc.Driver");
    Connection c = DriverManager.getConnection(
      "jdbc:mysql://rm-bp1tov1b3948fc5inbo.mysql.rds.aliyuncs.com:3306/aspt?useSSL=true&serverTimezone=GMT%2B8",
      "spd", "Spd@456ww");
    PreparedStatement ps = c.prepareStatement(
      "UPDATE sys_menu SET menu_name='科室年度领用', menu_type='C', path='deptAnnualConsume', component='datacenter/deptAnnualConsume/index', is_frame=1, is_cache=0, perms='datacenter:deptAnnualConsume:list', update_by='1', update_time=NOW() WHERE menu_id=1514");
    System.out.println("updated=" + ps.executeUpdate());
    ResultSet rs = c.createStatement().executeQuery("SELECT menu_id, menu_name, path, component, menu_type, perms FROM sys_menu WHERE menu_id=1514");
    while (rs.next()) System.out.println(rs.getLong(1)+"|"+rs.getString(2)+"|"+rs.getString(3)+"|"+rs.getString(4)+"|"+rs.getString(5)+"|"+rs.getString(6));
    c.close();
  }
}