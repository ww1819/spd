-- 采购合同主表（公共）
-- 单号规则：HT- + yyyyMMdd + 5位流水，租户内唯一

CREATE TABLE IF NOT EXISTS `purchase_contract` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `bill_no` varchar(64) NOT NULL COMMENT '单据号 HT-yyyyMMdd#####',
  `contract_no` varchar(64) DEFAULT NULL COMMENT '合同编号',
  `contract_amt` decimal(18,2) DEFAULT NULL COMMENT '合同金额',
  `supplier_id` bigint(20) DEFAULT NULL COMMENT '供应商ID',
  `bill_date` date DEFAULT NULL COMMENT '申请日期',
  `contract_start_date` date DEFAULT NULL COMMENT '合同开始日期',
  `contract_end_date` date DEFAULT NULL COMMENT '合同结束日期',
  `bill_status` char(1) DEFAULT '0' COMMENT '单据状态 0未提交 1未审核 2已审核',
  `audit_by` varchar(64) DEFAULT NULL COMMENT '审核人',
  `audit_by_name` varchar(64) DEFAULT NULL COMMENT '审核人姓名',
  `audit_date` datetime DEFAULT NULL COMMENT '审核日期',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `del_flag` char(1) DEFAULT '0' COMMENT '删除标志 0正常 1删除',
  `tenant_id` varchar(36) DEFAULT NULL COMMENT '租户ID',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_by_name` varchar(64) DEFAULT NULL COMMENT '申请人姓名',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_by_name` varchar(64) DEFAULT NULL COMMENT '更新者姓名',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `delete_by` varchar(64) DEFAULT NULL COMMENT '删除者',
  `delete_by_name` varchar(64) DEFAULT NULL COMMENT '删除者姓名',
  `delete_time` datetime DEFAULT NULL COMMENT '删除时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_purchase_contract_tenant_bill_no` (`tenant_id`, `bill_no`),
  KEY `idx_purchase_contract_bill_date` (`bill_date`),
  KEY `idx_purchase_contract_supplier` (`supplier_id`),
  KEY `idx_purchase_contract_status` (`bill_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='采购合同主表';
