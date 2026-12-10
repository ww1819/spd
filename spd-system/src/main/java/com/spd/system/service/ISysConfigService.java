package com.spd.system.service;

import java.util.List;
import com.spd.system.domain.SysConfig;

/**
 * 参数配置 服务层
 * 
 * @author spd
 */
public interface ISysConfigService
{
    /**
     * 查询参数配置信息
     * 
     * @param configId 参数配置ID
     * @return 参数配置信息
     */
    public SysConfig selectConfigById(Long configId);

    /**
     * 根据键名查询参数配置信息（有组织机构上下文时优先读本院覆盖）
     * 
     * @param configKey 参数键名
     * @return 参数键值
     */
    public String selectConfigByKey(String configKey);

    /**
     * 获取验证码开关
     * 
     * @return true开启，false关闭
     */
    public boolean selectCaptchaEnabled();

    /**
     * 查询参数配置列表（租户用户：全局模板 + 本院覆盖值）
     * 
     * @param config 参数配置信息
     * @return 参数配置集合
     */
    public List<SysConfig> selectConfigList(SysConfig config);

    /**
     * 按主键查询；租户用户返回叠加本院覆盖后的值
     */
    public SysConfig selectConfigByIdForCurrentUser(Long configId);

    /**
     * 新增参数配置
     * 
     * @param config 参数配置信息
     * @return 结果
     */
    public int insertConfig(SysConfig config);

    /**
     * 修改参数配置（平台写全局；机构管理员写本院覆盖）
     * 
     * @param config 参数配置信息
     * @return 结果
     */
    public int updateConfig(SysConfig config);

    /**
     * 按键名更新参数值（白名单场景由 Controller 约束；机构用户写本院覆盖）
     *
     * @param configKey 参数键名
     * @param configValue 参数键值
     * @param updateBy 更新人（user_id 字符串）
     * @return 结果行数；键不存在返回 0
     */
    public int updateConfigByKey(String configKey, String configValue, String updateBy);

    /**
     * 批量删除参数信息（平台删全局；机构仅清除本院覆盖）
     * 
     * @param configIds 需要删除的参数ID
     */
    public void deleteConfigByIds(Long[] configIds);

    /**
     * 加载参数缓存数据
     */
    public void loadingConfigCache();

    /**
     * 清空参数缓存数据
     */
    public void clearConfigCache();

    /**
     * 重置参数缓存数据（机构用户仅清本院覆盖缓存）
     */
    public void resetConfigCache();

    /**
     * 校验参数键名是否唯一
     * 
     * @param config 参数信息
     * @return 结果
     */
    public boolean checkConfigKeyUnique(SysConfig config);
}
