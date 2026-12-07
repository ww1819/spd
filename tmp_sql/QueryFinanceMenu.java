import java.sql.*;

public class QueryFinanceMenu {
  public static void main(String[] a) throws Exception {
    Class.forName("com.mysql.cj.jdbc.Driver");
    Connection c = DriverManager.getConnection(
        "jdbc:mysql://rm-bp1tov1b3948fc5inbo.mysql.rds.aliyuncs.com:3306/aspt?useSSL=true&serverTimezone=GMT%2B8",
        "spd", "Spd@456ww");
    Statement s = c.createStatement();
    ResultSet rs = s.executeQuery(
        "SELECT m.menu_id, m.menu_name, m.parent_id, m.order_num, m.path, m.component, m.menu_type, m.icon, "
            + "p.menu_name AS parent_name "
            + "FROM sys_menu m LEFT JOIN sys_menu p ON p.menu_id = m.parent_id "
            + "WHERE m.menu_id IN (1064,1065,1066) "
            + "OR m.parent_id IN (1064,1065) "
            + "OR m.menu_name IN ('财务管理','月结管理','结算管理','发票管理','发票录入') "
            + "ORDER BY m.parent_id, m.order_num, m.menu_id");
    while (rs.next()) {
      System.out.println(
          rs.getLong(1) + "|" + rs.getString(2)
              + "|parent=" + rs.getLong(3) + "(" + rs.getString(9) + ")"
              + "|order=" + rs.getInt(4)
              + "|path=" + rs.getString(5)
              + "|type=" + rs.getString(7)
              + "|icon=" + rs.getString(8));
    }
    c.close();
  }
}
