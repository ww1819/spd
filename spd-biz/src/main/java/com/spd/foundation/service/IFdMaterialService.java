package com.spd.foundation.service;

import java.util.List;
import java.util.Map;

import com.spd.foundation.domain.FdMaterial;
import com.spd.foundation.dto.MaterialImportAddDto;
import com.spd.foundation.dto.MaterialImportUpdateDto;
import com.spd.foundation.domain.FdMaterialChangeLog;
import com.spd.foundation.domain.FdMaterialStatusLog;
import com.spd.foundation.vo.MaterialTimelineVo;

/**
 * 耗材产品Service接口
 *
 * @author spd
 * @date 2023-12-23
 */
public interface IFdMaterialService
{
    /**
     * 查询耗材产品
     *
     * @param id 耗材产品主键
     * @return 耗材产品
     */
    public FdMaterial selectFdMaterialById(Long id);

    /**
     * 根据主条码(udi_no)或耗材编码查询产品档案（用于入库扫码带出产品）
     *
     * @param mainBarcode 主条码(udi_no)或耗材编码
     * @return 耗材产品，未匹配返回 null
     */
    FdMaterial getByMainBarcode(String mainBarcode);

    /**
     * 查询耗材产品列表
     *
     * @param fdMaterial 耗材产品
     * @return 耗材产品集合
     */
    public List<FdMaterial> selectFdMaterialList(FdMaterial fdMaterial);

    /**
     * 耗材产品列表总数（分页列表专用，无多表 JOIN）
     */
    long countFdMaterialList(FdMaterial fdMaterial);

    /**
     * 新增耗材产品
     *
     * @param fdMaterial 耗材产品
     * @return 结果
     */
    public int insertFdMaterial(FdMaterial fdMaterial);

    /**
     * 预览下一条可落库的产品编码（衡水三院按库房分类 GZ/DZ/SJ+5 位；其它为 6 位数字）。
     * 仅预览，不落库；真正新增时仍由 insert 规则再次生成/校验。
     *
     * @param storeroomId 库房分类 ID（衡水三院前缀编码时必填）
     * @return 建议编码
     */
    String previewNextMaterialCode(Long storeroomId);

    /**
     * 修改耗材产品
     *
     * @param fdMaterial 耗材产品
     * @return 结果
     */
    public int updateFdMaterial(FdMaterial fdMaterial);

    /** 绑定耗材与 HIS 收费项目（仅 his_charge_item_id，不走整包档案更新） */
    int bindMaterialHisChargeItem(Long materialId, String chargeItemId);

    /** 清空耗材与 HIS 收费项目对照（仅 his_charge_item_id） */
    int clearMaterialHisChargeItem(Long materialId);

    /** 对照履历：按耗材 / 收费项 / 关键词查询（currentOnly: true当前 false历史 null全部） */
    java.util.List<com.spd.foundation.domain.FdMaterialHisChargeBind> listMaterialHisChargeBinds(
        Long materialId, String chargeItemId, Boolean currentOnly,
        String materialKeyword, String chargeKeyword);

    /**
     * 异步按收费编码刷新统一计费镜像 value_level（仅 PENDING；key=chargeItemId, value=1/2/0）
     */
    void scheduleRefreshUnifiedValueLevels(String tenantId, Map<String, String> chargeItemToLevel);

    /**
     * 同步按收费编码刷新待核销统一镜像 value_level（单条维护用，保证保存后列表立即一致）
     * @return 更新行数
     */
    int refreshPendingUnifiedValueLevelNow(String tenantId, String chargeItemId, String valueLevel);

    /**
     * 按收费项手工标志重算本租户全部待核销统一镜像 value_level（已核销冻结）
     * @return 更新行数
     */
    int recalcPendingUnifiedValueLevels(String tenantId);
    /**
     * 批量删除耗材产品
     *
     * @param ids 需要删除的耗材产品主键集合
     * @return 结果
     */
    public int deleteFdMaterialByIds(Long ids);



    /**
     * 导入耗材档案数据
     *
     * @param fdmaterialList 耗材档案数据列表
     * @param isUpdateSupport 是否更新支持，如果已存在，则进行更新数据
     * @param operName 操作耗材档案
     * @return 结果
     */
    public String importFdMaterial(List<FdMaterial> fdmaterialList, Boolean isUpdateSupport, String operName);

    /**
     * 批量更新耗材产品名称简码
     *
     * @param ids 耗材ID列表
     */
    void updateReferred(List<Long> ids);

    /**
     * 批量修改产品档案（仅 DTO 中非空字段会写入）
     */
    int batchUpdateMaterials(com.spd.foundation.dto.MaterialBatchUpdateDto dto);

    /**
     * 产品档案停用：更新为停用并记录停用时间、停用人、停用原因
     *
     * @param materialId 产品档案ID
     * @param reason     停用原因
     */
    void disableMaterial(Long materialId, String reason);

    /**
     * 产品档案启用：更新为启用并记录启用时间、启用人、启用原因
     *
     * @param materialId 产品档案ID
     * @param reason     启用原因
     */
    void enableMaterial(Long materialId, String reason);

    /**
     * 查询产品档案启用停用记录列表（按时间倒序）
     *
     * @param materialId 产品档案ID
     * @return 启用停用记录列表
     */
    List<FdMaterialStatusLog> listStatusLogByMaterialId(Long materialId);

    /**
     * 查询产品档案变更记录列表（按时间倒序）
     *
     * @param materialId 产品档案ID
     * @return 变更记录列表
     */
    List<FdMaterialChangeLog> listChangeLogByMaterialId(Long materialId);

    /**
     * 查询产品档案时间轴（合并启用停用记录与变更记录，按变更时间倒序）
     *
     * @param materialId 产品档案ID
     * @return 时间轴列表
     */
    List<MaterialTimelineVo> getMaterialTimeline(Long materialId);

    /**
     * 产品档案详情页：入库记录-左侧供应商树数据
     */
    List<Map<String, Object>> listInboundSuppliers(Long materialId);

    /**
     * 产品档案详情页：入库记录-右侧明细数据
     */
    List<Map<String, Object>> listInboundRecords(Long materialId, Long supplierId, Long warehouseId,
                                                 String auditBeginTime, String auditEndTime, String orderMode);

    /**
     * 耗材档案新增导入：整单校验（HIS 已存在则整单拒绝等）
     */
    Map<String, Object> validateMaterialImportAdd(List<MaterialImportAddDto> list);

    /**
     * 耗材档案更新导入：整单校验
     */
    Map<String, Object> validateMaterialImportUpdate(List<MaterialImportUpdateDto> list);

    /**
     * 更新导入模板：勾选 ID（includeMaterialIds）或当前查询条件下的档案
     */
    java.util.List<MaterialImportUpdateDto> buildMaterialImportUpdateTemplate(FdMaterial query);

    /**
     * 更新导入：勾选创建系统中尚不存在的生产厂家
     */
    Map<String, Object> createFactoriesForMaterialImport(java.util.List<String> names);

    /**
     * 耗材档案新增导入落库（须先校验通过且 confirm=true）
     */
    String importMaterialImportAdd(List<MaterialImportAddDto> list, String operName, boolean confirm);

    /**
     * 新增导入：解析后建分块任务（不再整单二次全量校验，依赖前端已校验通过）
     */
    java.util.Map<String, Object> prepareMaterialImportAddTask(List<MaterialImportAddDto> list, String operName);

    /**
     * 新增导入：按块落库并回报真实进度
     */
    java.util.Map<String, Object> importMaterialImportAddChunk(String taskId, int limit);

    /**
     * 耗材档案更新导入落库（须先校验通过且 confirm=true）
     */
    String importMaterialImportUpdate(List<MaterialImportUpdateDto> list, String operName, boolean confirm);

    /**
     * 更新导入：解析后建分块任务
     */
    java.util.Map<String, Object> prepareMaterialImportUpdateTask(List<MaterialImportUpdateDto> list, String operName);

    /**
     * 更新导入：按块落库并回报真实进度
     */
    java.util.Map<String, Object> importMaterialImportUpdateChunk(String taskId, int limit);

//    /**
//     * 批量删除耗材产品
//     *
//     * @param ids 需要删除的耗材产品主键集合
//     * @return 结果
//     */
//    public int deleteFdMaterialByIds(Long[] ids);

//    /**
//     * 删除耗材产品信息
//     *
//     * @param id 耗材产品主键
//     * @return 结果
//     */
//    public int deleteFdMaterialById(Long id);
}
