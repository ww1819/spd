package com.spd.framework.runner;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import javax.sql.DataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.core.env.Environment;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Component;
import com.alibaba.druid.pool.DruidDataSource;

/**
 * 启动时按顺序执行 material SQL 脚本；并支持运维手工触发补全（不停服）。
 * <p>
 * 默认 {@code upgrade-only=true}：比对 {@code spd.sql.init.schema-version} 与库内
 * {@code spd.sql.init.applied_version}，版本未变则跳过；变更时存量跑增量脚本、空库跑全量。
 * 主路径在 {@code masterDataSource} 创建时早跑（早于业务 {@code @PostConstruct}）。
 * </p>
 *
 * @author spd
 */
@Component
@ConfigurationProperties(prefix = "spd.sql.init")
public class SqlInitRunner implements ApplicationRunner
{
    private static final Logger log = LoggerFactory.getLogger(SqlInitRunner.class);

    private static final String CONFIG_KEY_APPLIED_VERSION = "spd.sql.init.applied_version";
    private static final String CONFIG_KEY_LAST_RUN = "spd.sql.init.last_run";

    /** 空库探测：材料主数据表存在则视为存量库 */
    private static final String CORE_TABLE_PROBE = "fd_material";

    private static final String[] DEFAULT_FULL_SCRIPTS = {
        "table.sql",
        "cleanup_duplicate_fd_supplier_factory.sql",
        "column.sql",
        "mat_scm_archive.sql",
        "view.sql",
        "trigger.sql",
        "procedure.sql",
        "function.sql",
        "menu.sql",
        "menu_dir_restructure.sql",
        "insert.sql",
        "focus18_data.sql",
        "data_integrity.sql",
        "sql_init_manual_menu.sql"
    };

    private static final String[] DEFAULT_UPGRADE_SCRIPTS = {
        "procedure.sql",
        "column.sql",
        "mat_scm_archive.sql",
        "view.sql",
        "menu.sql",
        "menu_dir_restructure.sql",
        "insert.sql",
        "sql_init_manual_menu.sql"
    };

    /** 全 JVM 只执行一次（早跑成功后 ApplicationRunner 跳过） */
    private static final AtomicBoolean EXECUTED = new AtomicBoolean(false);

    /** 手工补全单任务锁 */
    private static final AtomicBoolean MANUAL_RUNNING = new AtomicBoolean(false);

    /** 最近一次手工执行摘要（供 status 查询） */
    private static final AtomicReference<Map<String, Object>> LAST_MANUAL_RESULT = new AtomicReference<>();

    private final DataSource masterDataSource;
    private final ResourceLoader resourceLoader;

    private boolean enabled = true;
    private String location = "classpath:sql/mysql/";
    private boolean failOnError = false;
    /** 版本未变则跳过（推荐生产） */
    private boolean upgradeOnly = true;
    /** 结构版本；改 material DDL/菜单脚本时手动 +1 */
    private String schemaVersion = "1";
    private String upgradeScripts = String.join(",", DEFAULT_UPGRADE_SCRIPTS);
    private String fullScripts = String.join(",", DEFAULT_FULL_SCRIPTS);

    public SqlInitRunner(
            @Qualifier("masterDataSource") DataSource masterDataSource,
            ResourceLoader resourceLoader)
    {
        this.masterDataSource = masterDataSource;
        this.resourceLoader = resourceLoader;
    }

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public boolean isFailOnError() { return failOnError; }
    public void setFailOnError(boolean failOnError) { this.failOnError = failOnError; }
    public boolean isUpgradeOnly() { return upgradeOnly; }
    public void setUpgradeOnly(boolean upgradeOnly) { this.upgradeOnly = upgradeOnly; }
    public String getSchemaVersion() { return schemaVersion; }
    public void setSchemaVersion(String schemaVersion) { this.schemaVersion = schemaVersion; }
    public String getUpgradeScripts() { return upgradeScripts; }
    public void setUpgradeScripts(String upgradeScripts) { this.upgradeScripts = upgradeScripts; }
    public String getFullScripts() { return fullScripts; }
    public void setFullScripts(String fullScripts) { this.fullScripts = fullScripts; }

    /**
     * 查询结构补全状态（供运维页展示）。
     */
    public Map<String, Object> manualStatus()
    {
        Map<String, Object> data = new LinkedHashMap<>(16);
        data.put("enabled", enabled);
        data.put("upgradeOnly", upgradeOnly);
        data.put("schemaVersion", trim(schemaVersion));
        data.put("upgradeScripts", upgradeScripts);
        data.put("fullScripts", fullScripts);
        data.put("running", MANUAL_RUNNING.get());
        data.put("lastManualResult", LAST_MANUAL_RESULT.get());
        String applied = "";
        try (Connection conn = getRawConnection(masterDataSource, null, null, null))
        {
            applied = readAppliedVersion(conn);
        }
        catch (Exception e)
        {
            data.put("appliedReadError", e.getMessage());
        }
        data.put("appliedVersion", applied);
        data.put("versionMatched", trim(schemaVersion).equals(applied));
        return data;
    }

    /**
     * 手工执行结构补全（忽略版本相等跳过；单任务锁）。
     *
     * @param forceFull true=全量脚本；false=增量（空库仍自动全量）
     * @param operator 操作人（user_id 或登录名，写入 last_run）
     */
    public Map<String, Object> runManual(boolean forceFull, String operator)
    {
        Map<String, Object> result = new LinkedHashMap<>(20);
        String start = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
        result.put("startTime", start);
        result.put("operator", operator != null ? operator : "");
        result.put("forceFull", forceFull);
        result.put("schemaVersion", trim(schemaVersion));
        if (!MANUAL_RUNNING.compareAndSet(false, true))
        {
            result.put("success", false);
            result.put("busy", true);
            result.put("message", "已有结构补全任务在执行，请稍后再试");
            return result;
        }
        long t0 = System.currentTimeMillis();
        List<String> completed = new ArrayList<>();
        List<String> failed = new ArrayList<>();
        List<String> skippedMissing = new ArrayList<>();
        Connection probeConn = null;
        try
        {
            probeConn = getRawConnection(masterDataSource, null, null, null);
            String[] scripts;
            if (forceFull)
            {
                scripts = splitScriptList(fullScripts, DEFAULT_FULL_SCRIPTS);
                log.info("SqlInitRunner 手工全量补全 operator={}", operator);
            }
            else if (!coreTablesExist(probeConn))
            {
                scripts = splitScriptList(fullScripts, DEFAULT_FULL_SCRIPTS);
                log.info("SqlInitRunner 手工补全：空库，改跑全量 operator={}", operator);
                result.put("autoFullBecauseEmpty", true);
            }
            else
            {
                scripts = splitScriptList(upgradeScripts, DEFAULT_UPGRADE_SCRIPTS);
                log.info("SqlInitRunner 手工增量补全 operator={}", operator);
            }
            result.put("scripts", Arrays.asList(scripts));
            String loc = normalizeLocation(location);
            boolean hasError = false;
            for (String scriptName : scripts)
            {
                String path = loc + "material/" + scriptName;
                Resource resource = resourceLoader.getResource(path);
                if (!resource.exists())
                {
                    skippedMissing.add(scriptName);
                    continue;
                }
                try
                {
                    String content = readResource(resource);
                    List<String> statements = parseStatements(content);
                    Exception err = executeStatements(masterDataSource, statements, scriptName, false,
                            null, null, null);
                    if (err != null)
                    {
                        hasError = true;
                        failed.add(scriptName);
                    }
                    else
                    {
                        completed.add(scriptName);
                    }
                    log.info("手工结构补全脚本结束: {} err={}", scriptName, err != null);
                }
                catch (Exception e)
                {
                    hasError = true;
                    failed.add(scriptName);
                    log.error("手工结构补全脚本失败: {}", scriptName, e);
                }
            }
            result.put("completed", completed);
            result.put("failed", failed);
            result.put("skippedMissing", skippedMissing);
            result.put("success", !hasError);
            if (!hasError && schemaVersion != null && !trim(schemaVersion).isEmpty())
            {
                try
                {
                    if (probeConn != null)
                    {
                        try { probeConn.close(); } catch (Exception ignored) { }
                    }
                    probeConn = getRawConnection(masterDataSource, null, null, null);
                    recordAppliedVersion(probeConn, trim(schemaVersion), scripts);
                    // 追加操作人到 last_run
                    String last = "manual by " + (operator != null ? operator : "?") + " @ "
                            + new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
                    upsertConfig(probeConn, CONFIG_KEY_LAST_RUN, "SQL结构脚本-最近执行",
                            trimTo(last + "; " + String.join(",", scripts), 500));
                    result.put("appliedVersion", trim(schemaVersion));
                }
                catch (Exception e)
                {
                    log.warn("手工补全记录 applied_version 失败", e);
                    result.put("versionRecordError", e.getMessage());
                }
            }
            else if (hasError)
            {
                result.put("message", "执行有错误，未更新 applied_version");
            }
            else
            {
                result.put("message", "执行完成");
            }
        }
        catch (Exception e)
        {
            log.error("手工结构补全失败", e);
            result.put("success", false);
            result.put("message", e.getMessage());
        }
        finally
        {
            if (probeConn != null)
            {
                try { probeConn.close(); } catch (Exception ignored) { }
            }
            result.put("endTime", new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()));
            result.put("costMs", System.currentTimeMillis() - t0);
            LAST_MANUAL_RESULT.set(result);
            MANUAL_RUNNING.set(false);
        }
        return result;
    }

    /**
     * 在 {@code masterDataSource} 工厂方法内调用（早于业务 {@code @PostConstruct}）。
     */
    public static void runEarlyIfEnabled(DataSource masterDataSource, Environment env, ResourceLoader resourceLoader)
    {
        if (env == null || resourceLoader == null)
        {
            return;
        }
        Boolean on = env.getProperty("spd.sql.init.enabled", Boolean.class, true);
        if (!Boolean.TRUE.equals(on))
        {
            return;
        }
        String jdbcUrl = env.getProperty("spring.datasource.druid.master.url");
        String jdbcUser = env.getProperty("spring.datasource.druid.master.username");
        String jdbcPass = env.getProperty("spring.datasource.druid.master.password", "");
        if (jdbcUrl == null || jdbcUrl.trim().isEmpty())
        {
            log.warn("SqlInitRunner early：Environment 尚无 master.url，改由 ApplicationRunner 执行");
            return;
        }
        if (!EXECUTED.compareAndSet(false, true))
        {
            return;
        }
        String loc = normalizeLocation(env.getProperty("spd.sql.init.location", "classpath:sql/mysql/"));
        boolean fail = Boolean.TRUE.equals(env.getProperty("spd.sql.init.fail-on-error", Boolean.class, false));
        boolean upgradeOnly = !Boolean.FALSE.equals(env.getProperty("spd.sql.init.upgrade-only", Boolean.class, true));
        String schemaVer = trim(env.getProperty("spd.sql.init.schema-version", "1"));
        String upgradeCsv = env.getProperty("spd.sql.init.upgrade-scripts", String.join(",", DEFAULT_UPGRADE_SCRIPTS));
        String fullCsv = env.getProperty("spd.sql.init.full-scripts", String.join(",", DEFAULT_FULL_SCRIPTS));
        log.info("SqlInitRunner：用 Environment JDBC 配置早执行 material 脚本（早于业务 @PostConstruct）");
        try
        {
            runMaterialScripts(masterDataSource, resourceLoader, loc, fail, jdbcUrl.trim(), jdbcUser, jdbcPass,
                    upgradeOnly, schemaVer, upgradeCsv, fullCsv);
        }
        catch (RuntimeException ex)
        {
            EXECUTED.set(false);
            throw ex;
        }
    }

    @Override
    public void run(ApplicationArguments args) throws Exception
    {
        if (!enabled)
        {
            return;
        }
        if (!EXECUTED.compareAndSet(false, true))
        {
            log.info("SqlInitRunner：material 脚本已在 DataSource 创建时执行，跳过 ApplicationRunner");
            return;
        }
        log.info("SqlInitRunner：ApplicationRunner 兜底执行 material 脚本");
        runMaterialScripts(masterDataSource, resourceLoader, normalizeLocation(location), failOnError,
                null, null, null, upgradeOnly, trim(schemaVersion), upgradeScripts, fullScripts);
    }

    private static void runMaterialScripts(DataSource masterDataSource, ResourceLoader resourceLoader,
            String loc, boolean fail, String jdbcUrl, String jdbcUser, String jdbcPass,
            boolean upgradeOnly, String schemaVer, String upgradeCsv, String fullCsv)
            throws IllegalStateException
    {
        Connection probeConn = null;
        try
        {
            probeConn = getRawConnection(masterDataSource, jdbcUrl, jdbcUser, jdbcPass);
            if (upgradeOnly)
            {
                if (schemaVer == null || schemaVer.isEmpty())
                {
                    log.warn("SqlInitRunner：schema-version 为空，无法比对，跳过脚本");
                    return;
                }
                String applied = readAppliedVersion(probeConn);
                if (schemaVer.equals(applied))
                {
                    log.info("SqlInitRunner：结构版本未变，跳过 material 脚本 schema-version={}", schemaVer);
                    return;
                }
                log.info("SqlInitRunner：将执行 material 脚本 schema-version={} (applied={})",
                        schemaVer, applied == null || applied.isEmpty() ? "(none)" : applied);
            }
            else
            {
                log.warn("SqlInitRunner：upgrade-only=false，每次启动执行脚本 schema-version={}", schemaVer);
            }

            String[] scripts = resolveScripts(probeConn, upgradeOnly, upgradeCsv, fullCsv);
            boolean hasError = false;
            for (String scriptName : scripts)
            {
                String path = loc + "material/" + scriptName;
                Resource resource = resourceLoader.getResource(path);
                if (!resource.exists())
                {
                    log.debug("材料管理SQL 脚本不存在，跳过: {}", path);
                    continue;
                }
                try
                {
                    String content = readResource(resource);
                    List<String> statements = parseStatements(content);
                    Exception err = executeStatements(masterDataSource, statements, scriptName, fail,
                            jdbcUrl, jdbcUser, jdbcPass);
                    if (err != null)
                    {
                        hasError = true;
                        if (fail)
                        {
                            throw new IllegalStateException("材料管理SQL 脚本执行失败: " + scriptName, err);
                        }
                    }
                    log.info("材料管理SQL 脚本执行完成: {}", scriptName);
                }
                catch (IllegalStateException e)
                {
                    throw e;
                }
                catch (Exception e)
                {
                    hasError = true;
                    log.error("材料管理SQL 脚本执行失败: {}", scriptName, e);
                    if (fail)
                    {
                        throw new IllegalStateException("材料管理SQL 脚本执行失败: " + scriptName, e);
                    }
                }
            }

            if (upgradeOnly && schemaVer != null && !schemaVer.isEmpty())
            {
                if (hasError)
                {
                    log.warn("SqlInitRunner：执行有错误，不更新 applied_version");
                }
                else
                {
                    try
                    {
                        // 连接可能已超时，重新取
                        if (probeConn != null)
                        {
                            try { probeConn.close(); } catch (Exception ignored) { }
                        }
                        probeConn = getRawConnection(masterDataSource, jdbcUrl, jdbcUser, jdbcPass);
                        recordAppliedVersion(probeConn, schemaVer, scripts);
                    }
                    catch (Exception e)
                    {
                        log.warn("SqlInitRunner：记录 applied_version 失败", e);
                    }
                }
            }
        }
        catch (IllegalStateException e)
        {
            throw e;
        }
        catch (Exception e)
        {
            log.error("SqlInitRunner：执行失败", e);
            if (fail)
            {
                throw new IllegalStateException("SqlInitRunner 执行失败", e);
            }
        }
        finally
        {
            if (probeConn != null)
            {
                try { probeConn.close(); } catch (Exception ignored) { }
            }
        }
    }

    private static String[] resolveScripts(Connection conn, boolean upgradeOnly, String upgradeCsv, String fullCsv)
    {
        String[] full = splitScriptList(fullCsv, DEFAULT_FULL_SCRIPTS);
        String[] upgrade = splitScriptList(upgradeCsv, DEFAULT_UPGRADE_SCRIPTS);
        if (!upgradeOnly)
        {
            return full;
        }
        if (!coreTablesExist(conn))
        {
            log.info("SqlInitRunner：检测到空库，执行全量脚本");
            return full;
        }
        log.info("SqlInitRunner：存量库，执行增量脚本");
        return upgrade;
    }

    private static boolean coreTablesExist(Connection conn)
    {
        String sql = "SELECT COUNT(1) FROM information_schema.tables "
                + "WHERE table_schema = DATABASE() AND table_name = '" + CORE_TABLE_PROBE + "'";
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql))
        {
            return rs.next() && rs.getInt(1) > 0;
        }
        catch (Exception e)
        {
            log.warn("SqlInitRunner：探测核心表失败，按存量增量处理", e);
            return true;
        }
    }

    private static String readAppliedVersion(Connection conn)
    {
        String sql = "SELECT config_value FROM sys_config WHERE config_key = ? LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql))
        {
            ps.setString(1, CONFIG_KEY_APPLIED_VERSION);
            try (ResultSet rs = ps.executeQuery())
            {
                if (rs.next())
                {
                    return trim(rs.getString(1));
                }
            }
        }
        catch (Exception e)
        {
            log.debug("SqlInitRunner：读取 applied_version 失败（可能尚未建表）: {}", e.getMessage());
        }
        return "";
    }

    private static void recordAppliedVersion(Connection conn, String ver, String[] scripts) throws Exception
    {
        String now = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
        String lastRun = trimTo(ver + "@" + now + ";" + String.join(",", scripts), 500);
        upsertConfig(conn, CONFIG_KEY_APPLIED_VERSION, "SQL结构脚本-已应用版本", ver);
        upsertConfig(conn, CONFIG_KEY_LAST_RUN, "SQL结构脚本-最近执行", lastRun);
        log.info("SqlInitRunner：已记录 applied_version={}", ver);
    }

    private static void upsertConfig(Connection conn, String key, String name, String value) throws Exception
    {
        String select = "SELECT config_id FROM sys_config WHERE config_key = ? LIMIT 1";
        Long id = null;
        try (PreparedStatement ps = conn.prepareStatement(select))
        {
            ps.setString(1, key);
            try (ResultSet rs = ps.executeQuery())
            {
                if (rs.next())
                {
                    id = rs.getLong(1);
                }
            }
        }
        if (id != null)
        {
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE sys_config SET config_value = ?, update_by = 'sql-init', update_time = NOW() WHERE config_id = ?"))
            {
                ps.setString(1, value);
                ps.setLong(2, id);
                ps.executeUpdate();
            }
        }
        else
        {
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark) "
                            + "VALUES (?, ?, ?, 'Y', 'sql-init', NOW(), ?)"))
            {
                ps.setString(1, name);
                ps.setString(2, key);
                ps.setString(3, value);
                ps.setString(4, "由 SqlInitRunner 维护，请勿手工乱改");
                ps.executeUpdate();
            }
        }
    }

    private static String[] splitScriptList(String csv, String[] defaults)
    {
        if (csv == null || csv.trim().isEmpty())
        {
            return Arrays.copyOf(defaults, defaults.length);
        }
        List<String> out = new ArrayList<>();
        for (String part : csv.split(","))
        {
            String name = part != null ? part.trim() : "";
            if (!name.isEmpty())
            {
                out.add(name);
            }
        }
        return out.isEmpty() ? Arrays.copyOf(defaults, defaults.length) : out.toArray(new String[0]);
    }

    private static String trim(String s)
    {
        return s == null ? "" : s.trim();
    }

    private static String trimTo(String s, int max)
    {
        if (s == null)
        {
            return "";
        }
        return s.length() <= max ? s : s.substring(0, max - 3) + "...";
    }

    private static String normalizeLocation(String location)
    {
        if (location == null || location.isEmpty())
        {
            return "classpath:sql/mysql/";
        }
        return location.endsWith("/") ? location : location + "/";
    }

    private static String readResource(Resource resource) throws IOException
    {
        try (Reader reader = new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8))
        {
            StringBuilder sb = new StringBuilder();
            char[] buf = new char[4096];
            int n;
            while ((n = reader.read(buf)) >= 0)
            {
                sb.append(buf, 0, n);
            }
            return sb.toString();
        }
    }

    private static List<String> parseStatements(String content)
    {
        List<String> statements = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        for (String line : content.split("\\r?\\n", -1))
        {
            if (line.trim().equals("/"))
            {
                String stmt = current.toString().trim();
                if (!stmt.isEmpty())
                {
                    statements.add(stmt);
                }
                current.setLength(0);
                continue;
            }
            current.append(line).append("\n");
        }
        String stmt = current.toString().trim();
        if (!stmt.isEmpty())
        {
            statements.add(stmt);
        }
        return statements;
    }

    private static boolean isCommentOrBlankOnly(String sql)
    {
        String s = sql.trim();
        if (s.isEmpty()) return true;
        boolean inBlock = false;
        StringBuilder sb = new StringBuilder();
        for (String line : s.split("\\r?\\n"))
        {
            String t = line.trim();
            if (inBlock) { if (t.endsWith("*/")) inBlock = false; continue; }
            if (t.startsWith("/*")) { inBlock = !t.contains("*/"); continue; }
            if (t.isEmpty() || t.startsWith("--")) continue;
            sb.append(t).append(' ');
        }
        return sb.toString().trim().isEmpty();
    }

    /** @return 首条错误；无错误返回 null */
    private static Exception executeStatements(DataSource masterDataSource, List<String> statements, String scriptName,
            boolean failOnError, String jdbcUrl, String jdbcUser, String jdbcPass) throws Exception
    {
        Connection conn = getRawConnection(masterDataSource, jdbcUrl, jdbcUser, jdbcPass);
        Exception firstError = null;
        try
        {
            for (String sql : statements)
            {
                sql = sql.trim();
                if (sql.isEmpty() || isCommentOrBlankOnly(sql))
                {
                    continue;
                }
                Exception err = executeOne(conn, sql, scriptName);
                if (err != null && isConnectionClosedOrTimeout(err))
                {
                    try { conn.close(); } catch (Exception ignored) { }
                    conn = getRawConnection(masterDataSource, jdbcUrl, jdbcUser, jdbcPass);
                    err = executeOne(conn, sql, scriptName);
                }
                if (err != null && firstError == null)
                {
                    firstError = err;
                }
            }
            if (failOnError && firstError != null)
            {
                throw firstError;
            }
            return firstError;
        }
        finally
        {
            if (conn != null)
            {
                try { conn.close(); } catch (Exception ignored) { }
            }
        }
    }

    private static Exception executeOne(Connection conn, String sql, String scriptName)
    {
        try (Statement st = conn.createStatement())
        {
            st.execute(sql);
            consumeAllResults(st);
            return null;
        }
        catch (Exception e)
        {
            log.warn("执行单条 SQL 失败 [{}]: {}", scriptName, sql.substring(0, Math.min(80, sql.length())) + "...", e);
            return e;
        }
    }

    private static boolean isConnectionClosedOrTimeout(Exception e)
    {
        if (e == null) return false;
        String msg = e.getMessage();
        if (msg != null && (msg.contains("connection closed") || msg.contains("Connection closed")
                || msg.contains("No operations allowed after connection closed")
                || msg.contains("Communications link failure") || msg.contains("Read timed out")))
        {
            return true;
        }
        Throwable cause = e.getCause();
        return cause != null && cause != e && isConnectionClosedOrTimeout(cause instanceof Exception ? (Exception) cause : new Exception(cause));
    }

    private static void consumeAllResults(Statement st) throws java.sql.SQLException
    {
        while (true)
        {
            if (st.getMoreResults(Statement.CLOSE_CURRENT_RESULT))
            {
                continue;
            }
            if (st.getUpdateCount() == -1)
            {
                break;
            }
        }
    }

    private static final int SOCKET_TIMEOUT_MS = 300_000;

    private static Connection getRawConnection(DataSource masterDataSource, String jdbcUrl, String jdbcUser,
            String jdbcPass) throws Exception
    {
        if (jdbcUrl != null && !jdbcUrl.trim().isEmpty())
        {
            String url = appendSocketTimeout(jdbcUrl.trim(), SOCKET_TIMEOUT_MS);
            return DriverManager.getConnection(url, jdbcUser, jdbcPass != null ? jdbcPass : "");
        }
        if (masterDataSource instanceof DruidDataSource)
        {
            DruidDataSource druid = (DruidDataSource) masterDataSource;
            if (druid.getUrl() != null && !druid.getUrl().isEmpty())
            {
                String url = appendSocketTimeout(druid.getUrl(), SOCKET_TIMEOUT_MS);
                return DriverManager.getConnection(url, druid.getUsername(), druid.getPassword());
            }
        }
        if (masterDataSource != null)
        {
            return masterDataSource.getConnection();
        }
        throw new IllegalStateException("SqlInitRunner：无可用 JDBC 连接（url 为空且无 DataSource）");
    }

    private static String appendSocketTimeout(String url, int timeoutMs)
    {
        if (url == null) return url;
        if (url.contains("socketTimeout=")) return url;
        return url + (url.contains("?") ? "&" : "?") + "socketTimeout=" + timeoutMs;
    }
}
