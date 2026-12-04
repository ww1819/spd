import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;

public class tmp_AddContractPdfFiles {
    public static void main(String[] args) throws Exception {
        Class.forName("com.mysql.cj.jdbc.Driver");
        String url = "jdbc:mysql://rm-bp1tov1b3948fc5inbo.mysql.rds.aliyuncs.com:3306/aspt?useUnicode=true&characterEncoding=utf8&useSSL=true&serverTimezone=GMT%2B8";
        try (Connection conn = DriverManager.getConnection(url, "spd", "Spd@456ww");
             Statement st = conn.createStatement()) {
            try {
                st.execute("CALL add_table_column('purchase_contract', 'pdf_files', 'text', 'contract pdf files json', NULL)");
                System.out.println("OK pdf_files");
            } catch (Exception e) {
                System.out.println("ERR " + e.getMessage());
            }
            try (ResultSet rs = st.executeQuery("SHOW COLUMNS FROM purchase_contract LIKE 'pdf_files'")) {
                while (rs.next()) {
                    System.out.println(rs.getString("Field") + " " + rs.getString("Type"));
                }
            }
        }
    }
}
