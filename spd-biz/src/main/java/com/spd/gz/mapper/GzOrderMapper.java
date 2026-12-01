package com.spd.gz.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.spd.gz.domain.GzOrder;
import com.spd.gz.domain.GzOrderEntry;
import com.spd.gz.domain.GzOrderEntryInhospitalcodeList;

/**
 * 高值入库Mapper接口
 *
 * @author spd
 * @date 2024-06-11
 */
public interface GzOrderMapper
{
    /**
     * 查询高值入库
     *
     * @param id 高值入库主键
     * @return 高值入库
     */
    public GzOrder selectGzOrderById(Long id);

    /**
     * 查询高值入库列表
     *
     * @param gzOrder 高值入库
     * @return 高值入库集合
     */
    public List<GzOrder> selectGzOrderList(GzOrder gzOrder);

    /**
     * 新增高值入库
     *
     * @param gzOrder 高值入库
     * @return 结果
     */
    public int insertGzOrder(GzOrder gzOrder);

    /**
     * 修改高值入库
     *
     * @param gzOrder 高值入库
     * @return 结果
     */
    public int updateGzOrder(GzOrder gzOrder);

    /** 逻辑删除（设置 del_flag、delete_by、delete_time） */
    public int deleteGzOrderById(@Param("id") Long id, @Param("deleteBy") String deleteBy);

    /**
     * 批量新增高值退货明细
     *
     * @param gzOrderEntryList 高值退货明细列表
     * @return 结果
     */
    public int batchGzOrderEntry(List<GzOrderEntry> gzOrderEntryList);


    /** 逻辑删除高值入库明细 */
    public int deleteGzOrderEntryByParenId(@Param("parenId") Long parenId, @Param("deleteBy") String deleteBy);

    /**
     * 查询当天最大的单号
     * @param prefix 单号前缀（GZRK或GZCK）
     * @param date 日期
     * @return
     */
    String selectMaxBillNo(@Param("prefix") String prefix, @Param("date") String date);

    /**
     * 逻辑删除
     * @param entry
     * @return
     */
    int updateGzOrderEntry(GzOrderEntry entry);

    /**
     * 查询主单下有效明细ID列表
     */
    List<Long> selectActiveOrderEntryIdsByParenId(@Param("parenId") Long parenId);

    /**
     * 查询主单下有效明细
     */
    List<GzOrderEntry> selectActiveOrderEntriesByParenId(@Param("parenId") Long parenId);

    /**
     * 按明细ID更新高值入库明细（增量更新）
     */
    int updateGzOrderEntryById(GzOrderEntry entry);

    /**
     * 将主单下未删除明细的 supplier_id 统一为主表供应商（备货验收等以主表为准）
     */
    int updateGzOrderEntrySupplierIdByParenId(@Param("parenId") Long parenId, @Param("supplierId") Long supplierId,
        @Param("updateBy") String updateBy);

    /**
     * 主单下备货院内码明细（gz_order_entry_inhospitalcode_list）
     */
    List<GzOrderEntryInhospitalcodeList> selectInhospitalcodeListByParentId(@Param("parentId") Long parentId);

    /** 按院内码统计已生成的备货验收条码行（全局唯一校验） */
    int countInhospitalcodeByCode(@Param("inHospitalCode") String inHospitalCode);

    /**
     * 根据院内码查询是否有未出库的出库单
     * @param inHospitalCode 院内码
     * @return 出库单号列表
     */
    List<String> selectOutboundOrderNosByInHospitalCode(String inHospitalCode);

    /**
     * 备货出库引用窗：已审核验收单列表（按仓库/申请科室/引用状态）
     */
    List<GzOrder> selectAuditedAcceptanceForShipmentRef(GzOrder query);

    long countAcceptanceBarcodeLines(@Param("parentId") Long parentId);

    long countShipmentOccupiedBarcodeLines(@Param("acceptanceOrderId") Long acceptanceOrderId);

    int updateShipmentRefStatus(@Param("id") Long id, @Param("shipmentRefStatus") Integer shipmentRefStatus);

    long countThOccupiedBarcodeLines(@Param("acceptanceOrderId") Long acceptanceOrderId);

    int updateThRefStatus(@Param("id") Long id, @Param("thRefStatus") Integer thRefStatus);

    /**
     * 新增院内码明细列表
     */
    int insertGzOrderEntryInhospitalcodeList(GzOrderEntryInhospitalcodeList row);

    /**
     * 更新备货院内码行快照（审核后打印/归属查询）
     */
    int updateGzOrderEntryInhospitalcodeListSnapshots(GzOrderEntryInhospitalcodeList row);
}
