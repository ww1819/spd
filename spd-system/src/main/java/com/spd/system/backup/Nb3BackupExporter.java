package com.spd.system.backup;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.zip.GZIPOutputStream;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.alibaba.fastjson2.JSONWriter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 导出 Navicat 兼容的 .nb3 备份（tar 包：meta.json + 每表 meta/data gzip）。
 */
public class Nb3BackupExporter
{
    private static final Logger log = LoggerFactory.getLogger(Nb3BackupExporter.class);

    /** 行分隔符（Navicat 使用 ASCII RS=0x1E） */
    private static final char ROW_SEP = 0x1E;

    /** 单个 data 分片约 1MB 未压缩文本 */
    private static final int CHUNK_SOFT_LIMIT = 1024 * 1024;

    private Nb3BackupExporter()
    {
    }

    /**
     * @param conn 已打开的 JDBC 连接
     * @param schema 库名
     * @param tables 基表名列表
     * @param outNb3 目标 .nb3 文件
     * @return 导出表数量
     */
    public static int export(Connection conn, String schema, List<String> tables, File outNb3) throws Exception
    {
        long start = System.currentTimeMillis() / 1000L;
        File workDir = Files.createTempDirectory("spd-nb3-").toFile();
        try
        {
            JSONArray objects = new JSONArray();
            for (String table : tables)
            {
                JSONObject obj = exportOneTable(conn, table, workDir);
                if (obj != null)
                {
                    objects.add(obj);
                }
            }
            long end = System.currentTimeMillis() / 1000L;
            JSONObject root = new JSONObject();
            root.put("MetaVersion", "30101");
            root.put("DatabaseType", "MYSQL");
            root.put("ServiceProvider", "");
            root.put("Catalog", "");
            root.put("Schema", schema == null ? "" : schema);
            root.put("StartTime", String.valueOf(start));
            root.put("EndTime", String.valueOf(end));
            root.put("Encryption", "None");
            root.put("Comment", "SPD built-in JDBC backup");
            root.put("Objects", objects);

            File metaFile = new File(workDir, "meta.json");
            Files.write(metaFile.toPath(),
                JSON.toJSONBytes(root, JSONWriter.Feature.PrettyFormat));

            packTar(workDir, outNb3);
            return objects.size();
        }
        finally
        {
            deleteRecursively(workDir);
        }
    }

    private static JSONObject exportOneTable(Connection conn, String table, File workDir) throws Exception
    {
        String uuid = UUID.randomUUID().toString();
        String qTable = quoteIdent(table);

        String ddl;
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SHOW CREATE TABLE " + qTable))
        {
            if (!rs.next())
            {
                log.warn("跳过表 {}：SHOW CREATE TABLE 无结果", table);
                return null;
            }
            ddl = rs.getString(2);
        }

        List<String> fields = new ArrayList<>();
        List<File> dataParts = new ArrayList<>();
        long rows = 0;

        try (Statement st = conn.createStatement(ResultSet.TYPE_FORWARD_ONLY, ResultSet.CONCUR_READ_ONLY))
        {
            st.setFetchSize(Integer.MIN_VALUE);
            try (ResultSet rs = st.executeQuery("SELECT * FROM " + qTable))
            {
                ResultSetMetaData meta = rs.getMetaData();
                int colCount = meta.getColumnCount();
                for (int i = 1; i <= colCount; i++)
                {
                    fields.add(meta.getColumnLabel(i));
                }

                StringBuilder chunk = new StringBuilder(Math.min(CHUNK_SOFT_LIMIT, 64 * 1024));
                int partIndex = 0;
                boolean needSep = false;
                while (rs.next())
                {
                    if (needSep)
                    {
                        // Navicat：行尾 RS(0x1E) + LF
                        chunk.append(ROW_SEP).append('\n');
                    }
                    chunk.append('(');
                    for (int i = 1; i <= colCount; i++)
                    {
                        if (i > 1)
                        {
                            chunk.append(", ");
                        }
                        chunk.append(sqlLiteral(rs, i, meta.getColumnType(i)));
                    }
                    chunk.append(')');
                    needSep = true;
                    rows++;

                    if (chunk.length() >= CHUNK_SOFT_LIMIT)
                    {
                        dataParts.add(writeGzip(workDir, String.format("%s.data.%05d.sql.gz", uuid, partIndex++),
                            chunk.toString()));
                        chunk.setLength(0);
                        needSep = false;
                    }
                }
                if (chunk.length() > 0)
                {
                    dataParts.add(writeGzip(workDir, String.format("%s.data.%05d.sql.gz", uuid, partIndex),
                        chunk.toString()));
                }
            }
        }

        JSONArray dataArr = new JSONArray();
        for (File part : dataParts)
        {
            JSONObject d = new JSONObject();
            d.put("Filename", part.getName());
            d.put("Checksum", sha1HexUpper(Files.readAllBytes(part.toPath())));
            dataArr.add(d);
        }

        JSONObject tableMeta = new JSONObject(new LinkedHashMap<String, Object>());
        tableMeta.put("MetaVersion", "30101");
        tableMeta.put("Name", table);
        tableMeta.put("Type", "Table");
        tableMeta.put("DDL", ddl);
        tableMeta.put("SubDDL", new JSONArray());
        tableMeta.put("AutoIncrement", "");
        tableMeta.put("Fields", fields);
        tableMeta.put("TriggerDDL", new JSONArray());
        tableMeta.put("IndexDDL", new JSONArray());
        tableMeta.put("Data", dataArr);

        File metaGz = writeGzip(workDir, uuid + ".meta.json.gz",
            JSON.toJSONString(tableMeta, JSONWriter.Feature.PrettyFormat));

        JSONObject object = new JSONObject(new LinkedHashMap<String, Object>());
        object.put("UUID", uuid);
        object.put("Type", "Table");
        object.put("Name", table);
        object.put("Rows", String.valueOf(rows));
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("Filename", metaGz.getName());
        metadata.put("Checksum", sha1HexUpper(Files.readAllBytes(metaGz.toPath())));
        object.put("Metadata", metadata);
        return object;
    }

    private static File writeGzip(File dir, String name, String content) throws Exception
    {
        File f = new File(dir, name);
        try (GZIPOutputStream gz = new GZIPOutputStream(new FileOutputStream(f));
             OutputStreamWriter osw = new OutputStreamWriter(gz, StandardCharsets.UTF_8);
             BufferedWriter w = new BufferedWriter(osw, 64 * 1024))
        {
            w.write(content);
        }
        return f;
    }

    private static void packTar(File workDir, File outNb3) throws Exception
    {
        File[] files = workDir.listFiles();
        if (files == null)
        {
            throw new IllegalStateException("临时目录为空");
        }
        // meta.json 放最前，便于工具识别
        List<File> ordered = new ArrayList<>();
        File meta = new File(workDir, "meta.json");
        if (meta.exists())
        {
            ordered.add(meta);
        }
        for (File f : files)
        {
            if (f.isFile() && !"meta.json".equals(f.getName()))
            {
                ordered.add(f);
            }
        }
        try (FileOutputStream fos = new FileOutputStream(outNb3))
        {
            for (File f : ordered)
            {
                writeTarEntry(fos, f.getName(), Files.readAllBytes(f.toPath()));
            }
            // two 512-byte zero blocks
            fos.write(new byte[1024]);
        }
    }

    private static void writeTarEntry(FileOutputStream fos, String name, byte[] data) throws Exception
    {
        byte[] header = new byte[512];
        byte[] nameBytes = name.getBytes(StandardCharsets.US_ASCII);
        if (nameBytes.length > 100)
        {
            throw new IllegalArgumentException("tar 文件名过长: " + name);
        }
        System.arraycopy(nameBytes, 0, header, 0, nameBytes.length);
        // mode 0644
        writeOctal(header, 100, 8, 0644);
        writeOctal(header, 108, 8, 0); // uid
        writeOctal(header, 116, 8, 0); // gid
        writeOctal(header, 124, 12, data.length);
        writeOctal(header, 136, 12, System.currentTimeMillis() / 1000L);
        // checksum 字段先填空格（计算时按空格计）
        for (int i = 148; i < 156; i++)
        {
            header[i] = ' ';
        }
        header[156] = '0'; // regular file
        // magic ustar
        byte[] magic = "ustar".getBytes(StandardCharsets.US_ASCII);
        System.arraycopy(magic, 0, header, 257, magic.length);
        header[262] = '0';
        header[263] = '0';
        // checksum：6 位八进制 + NUL + space
        long sum = 0;
        for (byte b : header)
        {
            sum += (b & 0xFF);
        }
        String chk = String.format("%06o", sum);
        byte[] chkBytes = chk.getBytes(StandardCharsets.US_ASCII);
        System.arraycopy(chkBytes, 0, header, 148, 6);
        header[154] = 0;
        header[155] = ' ';

        fos.write(header);
        fos.write(data);
        int pad = (512 - (data.length % 512)) % 512;
        if (pad > 0)
        {
            fos.write(new byte[pad]);
        }
    }

    /** POSIX ustar：定长八进制字段，末字节为 NUL（size/mtime 为 12 字节时常见）。 */
    private static void writeOctal(byte[] header, int offset, int length, long value)
    {
        String s = Long.toOctalString(value);
        int digitLen = length - 1;
        if (s.length() > digitLen)
        {
            throw new IllegalArgumentException("octal field overflow");
        }
        int pad = digitLen - s.length();
        for (int i = 0; i < pad; i++)
        {
            header[offset + i] = '0';
        }
        byte[] digits = s.getBytes(StandardCharsets.US_ASCII);
        System.arraycopy(digits, 0, header, offset + pad, digits.length);
        header[offset + length - 1] = 0;
    }

    private static String sqlLiteral(ResultSet rs, int index, int jdbcType) throws Exception
    {
        Object obj = rs.getObject(index);
        if (obj == null || rs.wasNull())
        {
            return "NULL";
        }
        switch (jdbcType)
        {
            case Types.BOOLEAN:
            case Types.BIT:
                if (obj instanceof Boolean)
                {
                    return ((Boolean) obj) ? "1" : "0";
                }
                return rs.getInt(index) == 0 ? "0" : "1";
            case Types.TINYINT:
            case Types.SMALLINT:
            case Types.INTEGER:
            case Types.BIGINT:
            case Types.FLOAT:
            case Types.REAL:
            case Types.DOUBLE:
            case Types.NUMERIC:
            case Types.DECIMAL:
                if (obj instanceof BigDecimal)
                {
                    return ((BigDecimal) obj).toPlainString();
                }
                return String.valueOf(obj);
            case Types.BINARY:
            case Types.VARBINARY:
            case Types.LONGVARBINARY:
            case Types.BLOB:
                byte[] bytes = rs.getBytes(index);
                if (bytes == null || bytes.length == 0)
                {
                    return "NULL";
                }
                return "0x" + toHex(bytes);
            case Types.DATE:
            case Types.TIME:
            case Types.TIMESTAMP:
            case Types.TIMESTAMP_WITH_TIMEZONE:
                return "'" + escapeSql(formatTemporal(obj)) + "'";
            default:
                // Connector/J 8 对 datetime 可能返回 LocalDateTime，按字符串再兜底规整
                if (obj instanceof java.util.Date || obj.getClass().getName().startsWith("java.time."))
                {
                    return "'" + escapeSql(formatTemporal(obj)) + "'";
                }
                return "'" + escapeSql(String.valueOf(obj)) + "'";
        }
    }

    private static String formatTemporal(Object obj)
    {
        if (obj instanceof Timestamp)
        {
            return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ROOT).format((Timestamp) obj);
        }
        if (obj instanceof java.sql.Date)
        {
            return new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format((java.sql.Date) obj);
        }
        if (obj instanceof java.sql.Time)
        {
            return new SimpleDateFormat("HH:mm:ss", Locale.ROOT).format((java.sql.Time) obj);
        }
        if (obj instanceof java.util.Date)
        {
            return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ROOT).format((java.util.Date) obj);
        }
        String t = String.valueOf(obj);
        // LocalDateTime.toString() -> 2023-08-23T11:08:22
        t = t.replace('T', ' ');
        int dot = t.indexOf('.');
        if (dot > 0)
        {
            t = t.substring(0, dot);
        }
        return t;
    }

    private static String toHex(byte[] bytes)
    {
        char[] hex = "0123456789ABCDEF".toCharArray();
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes)
        {
            sb.append(hex[(b >> 4) & 0xF]);
            sb.append(hex[b & 0xF]);
        }
        return sb.toString();
    }

    private static String escapeSql(String s)
    {
        StringBuilder sb = new StringBuilder(s.length() + 16);
        for (int i = 0; i < s.length(); i++)
        {
            char ch = s.charAt(i);
            switch (ch)
            {
                case '\\':
                    sb.append("\\\\");
                    break;
                case '\'':
                    sb.append("\\'");
                    break;
                case '\n':
                    sb.append("\\n");
                    break;
                case '\r':
                    sb.append("\\r");
                    break;
                case '\t':
                    sb.append("\\t");
                    break;
                case '\0':
                    sb.append("\\0");
                    break;
                case '\u001a':
                    sb.append("\\Z");
                    break;
                default:
                    sb.append(ch);
            }
        }
        return sb.toString();
    }

    private static String quoteIdent(String name)
    {
        return "`" + String.valueOf(name).replace("`", "``") + "`";
    }

    private static String sha1HexUpper(byte[] data) throws Exception
    {
        MessageDigest md = MessageDigest.getInstance("SHA-1");
        byte[] dig = md.digest(data);
        char[] hex = "0123456789ABCDEF".toCharArray();
        StringBuilder sb = new StringBuilder(dig.length * 2);
        for (byte b : dig)
        {
            sb.append(hex[(b >> 4) & 0xF]);
            sb.append(hex[b & 0xF]);
        }
        return sb.toString();
    }

    private static void deleteRecursively(File dir)
    {
        if (dir == null || !dir.exists())
        {
            return;
        }
        File[] files = dir.listFiles();
        if (files != null)
        {
            for (File f : files)
            {
                if (f.isDirectory())
                {
                    deleteRecursively(f);
                }
                else if (!f.delete())
                {
                    log.debug("临时文件删除失败: {}", f.getAbsolutePath());
                }
            }
        }
        if (!dir.delete())
        {
            log.debug("临时目录删除失败: {}", dir.getAbsolutePath());
        }
    }
}
