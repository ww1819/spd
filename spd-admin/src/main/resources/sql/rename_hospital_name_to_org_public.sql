-- 公共：参数「使用医院名称」更名为「组织机构名称」
-- 运行时键值优先取当前登录账号所属 sb_customer.customer_name（见 SysConfigController）

UPDATE sys_config
SET config_name = '组织机构名称',
    remark = '取当前登录账号所属组织机构名称'
WHERE config_key = 'sys.hospital.name';
