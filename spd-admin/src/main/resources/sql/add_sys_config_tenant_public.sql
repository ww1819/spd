-- =============================================================================
-- 公共：参数设置按组织机构隔离（租户覆盖表）
-- 全局模板仍在 sys_config；各机构在 sys_config_tenant 维护本院键值
-- 可重复执行
-- =============================================================================

CREATE TABLE IF NOT EXISTS `sys_config_tenant` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `tenant_id` varchar(64) NOT NULL COMMENT '组织机构ID(sb_customer.customer_id)',
  `config_key` varchar(100) NOT NULL COMMENT '参数键名',
  `config_name` varchar(100) DEFAULT NULL COMMENT '参数名称(可选)',
  `config_value` varchar(500) DEFAULT NULL COMMENT '参数键值(本院覆盖)',
  `config_type` char(1) DEFAULT 'N' COMMENT '系统内置(覆盖行一般为N)',
  `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_by_name` varchar(64) DEFAULT NULL COMMENT '创建者名称',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_by_name` varchar(64) DEFAULT NULL COMMENT '更新者名称',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_sys_config_tenant_key` (`tenant_id`, `config_key`),
  KEY `idx_sys_config_tenant_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='参数配置-组织机构覆盖';
