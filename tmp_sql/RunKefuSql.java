import java.sql.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
public class RunKefuSql {
  public static void main(String[] a) throws Exception {
    String url = "jdbc:mysql://rm-bp1tov1b3948fc5inbo.mysql.rds.aliyuncs.com:3306/aspt?useUnicode=true&characterEncoding=utf8&useSSL=true&serverTimezone=GMT%2B8";
    String user = "spd";
    String pass = "Spd@456ww";
    String sql = new String(Files.readAllBytes(Paths.get(a[0])), StandardCharsets.UTF_8);
    try (Connection c = DriverManager.getConnection(url, user, pass); Statement st = c.createStatement()) {
      StringBuilder cur = new StringBuilder();
      for (String line : sql.split("\n")) {
        String t = line.trim();
        if (t.startsWith("--") || t.isEmpty()) continue;
        cur.append(line).append('\n');
        if (t.endsWith(";")) {
          String s = cur.toString().trim();
          if (s.endsWith(";")) s = s.substring(0, s.length()-1).trim();
          if (!s.isEmpty()) {
            int n = st.executeUpdate(s);
            System.out.println("OK rows=" + n + " :: " + s.substring(0, Math.min(60, s.length())).replace('\n',' '));
          }
          cur.setLength(0);
        }
      }
      ResultSet rs = st.executeQuery("SELECT config_id, config_name, config_key, config_value FROM sys_config WHERE config_key='sys.kefu.info'");
      while (rs.next()) {
        System.out.println("ROW id=" + rs.getInt(1) + " name=" + rs.getString(2) + " key=" + rs.getString(3) + " value=[" + rs.getString(4).replace("\n","\\n") + "]");
      }
    }
  }
}