package com.spd.system.task;

import java.io.File;
import java.nio.file.Files;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import com.spd.common.utils.StringUtils;
import com.spd.system.backup.Nb3BackupExporter;
import com.spd.system.domain.SysDataBackupConfig;
import com.spd.system.mapper.SysDataBackupConfigMapper;

/**
 * Quartz 调用：dataBackupTask.execute(配置主键L)<br>
 * 内置 JDBC 直连导出 Navicat 兼容 .nb3（无需本机 mysqldump）。
 */
@Component("dataBackupTask")
public class DataBackupTask
{
    private static final Logger log = LoggerFactory.getLogger(DataBackupTask.class);

    private static final Pattern JDBC_MYSQL = Pattern.compile(
        "jdbc:mysql://([^/?:]+)(?::(\\d+))?/([^?]+)", Pattern.CASE_INSENSITIVE);

    @Autowired
    private SysDataBackupConfigMapper dataBackupConfigMapper;

    @Autowired
    private Environment environment;

    public void execute(Long configId)
    {
        if (configId == null)
        {
            log.warn("dataBackupTask: configId is null");
            return;
        }
        SysDataBackupConfig cfg = dataBackupConfigMapper.selectById(configId);
        if (cfg == null)
        {
            log.warn("dataBackupTask: config {} not found", configId);
            return;
        }
        if (!"1".equals(cfg.getEnabled()))
        {
            touchResult(cfg, "skipped", "配置已停用，跳过备份");
            return;
        }
        String dirPath = StringUtils.trim(cfg.getBackupPath());
        if (StringUtils.isEmpty(dirPath))
        {
            touchResult(cfg, "failed", "备份目录为空");
            return;
        }
        File dir = new File(dirPath);
        if (!dir.exists() && !dir.mkdirs())
        {
            touchResult(cfg, "failed", "无法创建备份目录: " + dirPath);
            return;
        }
        if (!dir.isDirectory() || !dir.canWrite())
        {
            touchResult(cfg, "failed", "备份目录不可写: " + dirPath);
            return;
        }

        DbConn conn = resolveDbConn();
        if (conn == null || StringUtils.isEmpty(conn.database))
        {
            touchResult(cfg, "failed", "无法解析主库 spring.datasource.druid.master.url，请检查配置");
            return;
        }

        String ts = new SimpleDateFormat("yyyyMMddHHmmss", Locale.ROOT).format(new Date());
        File nb3File = new File(dir, ts + ".nb3");
        try
        {
            List<String> tables = listBaseTables(conn);
            if (tables.isEmpty())
            {
                touchResult(cfg, "failed", "未发现可备份的基表（BASE TABLE），请检查数据库或权限");
                return;
            }

            String url = environment.getProperty("spring.datasource.druid.master.url");
            int exported;
            try (Connection c = DriverManager.getConnection(url, conn.user, conn.password))
            {
                exported = Nb3BackupExporter.export(c, conn.database, tables, nb3File);
            }

            if (!nb3File.exists() || nb3File.length() == 0)
            {
                touchResult(cfg, "failed", "内置 JDBC 备份输出为空");
                return;
            }
            applyRetention(cfg, dir);
            touchResult(cfg, "success",
                "已生成 " + nb3File.getName() + "（nb3/jdbc，" + exported + " 张表）");
        }
        catch (Exception e)
        {
            log.error("数据备份失败 configId={}", configId, e);
            try
            {
                Files.deleteIfExists(nb3File.toPath());
            }
            catch (Exception ignored)
            {
            }
            touchResult(cfg, "failed", truncate(e.getMessage(), 500));
        }
    }

    private void applyRetention(SysDataBackupConfig cfg, File dir)
    {
        Integer days = cfg.getRetainDays();
        if (days == null || days <= 0)
        {
            return;
        }
        long cutoff = System.currentTimeMillis() - days.longValue() * 86400000L;
        File[] files = dir.listFiles();
        if (files == null)
        {
            return;
        }
        for (File f : files)
        {
            String name = f.getName();
            boolean backupFile = f.isFile()
                && (name.endsWith(".nb3") || name.endsWith(".sql.gz"))
                && f.lastModified() < cutoff;
            if (backupFile)
            {
                if (!f.delete())
                {
                    log.warn("清理旧备份失败: {}", f.getAbsolutePath());
                }
            }
        }
    }

    private List<String> listBaseTables(DbConn conn)
    {
        String url = environment.getProperty("spring.datasource.druid.master.url");
        if (StringUtils.isEmpty(url))
        {
            return new ArrayList<>();
        }
        String sql =
            "SELECT TABLE_NAME FROM information_schema.TABLES WHERE TABLE_SCHEMA = ? AND TABLE_TYPE = 'BASE TABLE' ORDER BY TABLE_NAME";
        List<String> tables = new ArrayList<>();
        try (Connection c = DriverManager.getConnection(url, conn.user, conn.password);
             PreparedStatement ps = c.prepareStatement(sql))
        {
            ps.setString(1, conn.database);
            try (ResultSet rs = ps.executeQuery())
            {
                while (rs.next())
                {
                    String name = rs.getString(1);
                    if (StringUtils.isNotEmpty(name))
                    {
                        tables.add(name);
                    }
                }
            }
        }
        catch (Exception e)
        {
            log.warn("读取基表列表失败: {}", e.getMessage());
            return new ArrayList<>();
        }
        return tables;
    }

    private DbConn resolveDbConn()
    {
        String url = environment.getProperty("spring.datasource.druid.master.url");
        String user = environment.getProperty("spring.datasource.druid.master.username");
        String password = environment.getProperty("spring.datasource.druid.master.password");
        if (StringUtils.isEmpty(url))
        {
            return null;
        }
        Matcher m = JDBC_MYSQL.matcher(url);
        if (!m.find())
        {
            return null;
        }
        DbConn c = new DbConn();
        c.host = m.group(1);
        c.port = m.group(2) != null ? Integer.parseInt(m.group(2)) : 3306;
        c.database = m.group(3);
        c.user = user;
        c.password = password == null ? "" : password;
        return c;
    }

    private void touchResult(SysDataBackupConfig cfg, String status, String message)
    {
        SysDataBackupConfig u = new SysDataBackupConfig();
        u.setId(cfg.getId());
        u.setLastBackupTime(new Date());
        u.setLastBackupStatus(status);
        u.setLastBackupMessage(truncate(message, 500));
        dataBackupConfigMapper.updateLastResult(u);
    }

    private static String truncate(String s, int max)
    {
        if (s == null)
        {
            return null;
        }
        return s.length() <= max ? s : s.substring(0, max);
    }

    private static class DbConn
    {
        String host;
        int port = 3306;
        String database;
        String user;
        String password;
    }
}
