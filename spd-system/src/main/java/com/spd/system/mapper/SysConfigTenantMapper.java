package com.spd.system.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.spd.system.domain.SysConfigTenant;

/**
 * 参数配置-组织机构覆盖
 */
public interface SysConfigTenantMapper
{
    SysConfigTenant selectByTenantAndKey(@Param("tenantId") String tenantId, @Param("configKey") String configKey);

    List<SysConfigTenant> selectByTenantId(@Param("tenantId") String tenantId);

    int insertConfigTenant(SysConfigTenant row);

    int updateConfigTenant(SysConfigTenant row);

    int deleteByTenantAndKey(@Param("tenantId") String tenantId, @Param("configKey") String configKey);

    int deleteByTenantAndKeys(@Param("tenantId") String tenantId, @Param("configKeys") List<String> configKeys);
}
