-- =============================================================================
-- 公共：参数设置「客服信息」（sys.kefu.info）
-- 三行键值：
--   参数键值1 = 客服技术电话（默认 0000-00000000）
--   参数键值2 = 客服商务电话（默认 00000000000）
--   参数键值3 = 微信客服二维码 PNG 图片地址
-- 可重复执行；修改后请在参数设置点「刷新缓存」
-- 各院覆盖请写 sys_config_tenant（见 add_sys_config_tenant_public.sql）
-- =============================================================================

UPDATE sys_config
SET config_name = '客服信息',
    config_value = CONCAT('0000-00000000', CHAR(10), '00000000000', CHAR(10), ''),
    remark = '参数键值1=客服技术电话；参数键值2=客服商务电话；参数键值3=微信客服二维码PNG地址。顶栏客服弹窗读取本参数。',
    update_by = '1',
    update_time = NOW()
WHERE config_key = 'sys.kefu.info';

INSERT INTO sys_config (
  config_name, config_key, config_value, config_type, create_by, create_time, remark
)
SELECT
  '客服信息',
  'sys.kefu.info',
  CONCAT('0000-00000000', CHAR(10), '00000000000', CHAR(10), ''),
  'Y',
  'admin',
  NOW(),
  '参数键值1=客服技术电话；参数键值2=客服商务电话；参数键值3=微信客服二维码PNG地址。顶栏客服弹窗读取本参数。'
FROM DUAL
WHERE NOT EXISTS (
  SELECT 1 FROM sys_config WHERE config_key = 'sys.kefu.info'
);
