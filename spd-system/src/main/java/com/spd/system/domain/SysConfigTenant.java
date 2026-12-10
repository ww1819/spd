package com.spd.system.domain;

import com.spd.common.core.domain.BaseEntity;

/**
 * 参数配置-组织机构覆盖 sys_config_tenant
 * 全局模板在 sys_config；各机构在本表维护本院键值，互不影响。
 */
public class SysConfigTenant extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long id;
    /** 组织机构ID（sb_customer.customer_id） */
    private String tenantId;
    private String configKey;
    private String configName;
    private String configValue;
    private String configType;

    public Long getId()
    {
        return id;
    }

    public void setId(Long id)
    {
        this.id = id;
    }

    public String getTenantId()
    {
        return tenantId;
    }

    public void setTenantId(String tenantId)
    {
        this.tenantId = tenantId;
    }

    public String getConfigKey()
    {
        return configKey;
    }

    public void setConfigKey(String configKey)
    {
        this.configKey = configKey;
    }

    public String getConfigName()
    {
        return configName;
    }

    public void setConfigName(String configName)
    {
        this.configName = configName;
    }

    public String getConfigValue()
    {
        return configValue;
    }

    public void setConfigValue(String configValue)
    {
        this.configValue = configValue;
    }

    public String getConfigType()
    {
        return configType;
    }

    public void setConfigType(String configType)
    {
        this.configType = configType;
    }
}
