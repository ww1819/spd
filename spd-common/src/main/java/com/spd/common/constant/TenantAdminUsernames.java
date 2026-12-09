package com.spd.common.constant;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 机构默认管理员账号约定：开户首个为 aspt_01，同租户已存在则 aspt_02 递增；
 * 历史账号 super_01 仍视为机构管理员。
 */
public final class TenantAdminUsernames {

  /** 历史机构管理员账号 */
  public static final String LEGACY_SUPER = "super_01";

  /** 新开户账号前缀（aspt_01、aspt_02…） */
  public static final String ASPT_PREFIX = "aspt_";

  private static final Pattern ASPT_PATTERN = Pattern.compile("^aspt_(\\d+)$", Pattern.CASE_INSENSITIVE);

  private static final int MAX_SEQ = 99;

  private TenantAdminUsernames() {
  }

  /** 是否机构默认管理员用户名（aspt_NN 或历史 super_01） */
  public static boolean isTenantAdminUsername(String userName) {
    String name = trim(userName);
    if (name.isEmpty()) {
      return false;
    }
    if (LEGACY_SUPER.equalsIgnoreCase(name)) {
      return true;
    }
    return ASPT_PATTERN.matcher(name).matches();
  }

  /** 生成序号账号：aspt_01 … aspt_99 */
  public static String formatAspt(int seq) {
    if (seq < 1 || seq > MAX_SEQ) {
      throw new IllegalArgumentException("机构管理员序号超出范围: " + seq);
    }
    return String.format(Locale.ROOT, "aspt_%02d", seq);
  }

  public static int maxSeq() {
    return MAX_SEQ;
  }

  /** 从 aspt_NN 解析序号；非该格式返回 -1 */
  public static int parseAsptSeq(String userName) {
    Matcher m = ASPT_PATTERN.matcher(trim(userName));
    if (!m.matches()) {
      return -1;
    }
    try {
      return Integer.parseInt(m.group(1));
    } catch (NumberFormatException e) {
      return -1;
    }
  }

  private static String trim(String s) {
    return s == null ? "" : s.trim();
  }
}
