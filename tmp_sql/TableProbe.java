import java.sql.*;
public class TableProbe {
  public static void main(String[] a) throws Exception {
    Class.forName("com.mysql.cj.jdbc.Driver");
    Connection c = DriverManager.getConnection(
      "jdbc:mysql://rm-bp1tov1b3948fc5inbo.mysql.rds.aliyuncs.com:3306/aspt?useSSL=true&serverTimezone=GMT%2B8",
      "spd", "Spd@456ww");
    Statement s = c.createStatement();
    ResultSet rs = s.executeQuery("SHOW TABLES LIKE '%order%'");
    while (rs.next()) System.out.println(rs.getString(1));
    System.out.println("---cg---");
    rs = s.executeQuery("SHOW TABLES LIKE 'cg_%'");
    while (rs.next()) System.out.println(rs.getString(1));
    c.close();
  }
}