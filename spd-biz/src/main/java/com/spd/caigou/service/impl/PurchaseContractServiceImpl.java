package com.spd.caigou.service.impl;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.spd.caigou.domain.PurchaseContract;
import com.spd.caigou.domain.PurchaseContractEntry;
import com.spd.caigou.domain.PurchaseContractReportDetail;
import com.spd.caigou.mapper.PurchaseContractMapper;
import com.spd.caigou.service.IPurchaseContractService;
import com.spd.common.core.domain.model.LoginUser;
import com.spd.common.exception.ServiceException;
import com.spd.common.utils.DateUtils;
import com.spd.common.utils.SecurityUtils;
import com.spd.common.utils.StringUtils;
import com.spd.common.utils.rule.FillRuleUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 采购合同 Service
 * 单号：HT- + yyyyMMdd + 5位流水
 */
@Service
public class PurchaseContractServiceImpl implements IPurchaseContractService {

    private static final String BILL_PREFIX = "HT-";
    private static final int BILL_NO_RETRY = 5;
    private static final Object HT_BILL_NO_LOCK = new Object();

    @Autowired
    private PurchaseContractMapper purchaseContractMapper;

    @Override
    public PurchaseContract selectPurchaseContractById(Long id) {
        PurchaseContract bill = purchaseContractMapper.selectPurchaseContractById(id);
        if (bill == null) {
            return null;
        }
        SecurityUtils.ensureTenantAccess(bill.getTenantId());
        bill.setEntryList(purchaseContractMapper.selectEntryListByParentId(id));
        return bill;
    }

    @Override
    public List<PurchaseContract> selectPurchaseContractList(PurchaseContract query) {
        if (query != null && StringUtils.isEmpty(query.getTenantId())
            && StringUtils.isNotEmpty(SecurityUtils.getCustomerId())) {
            query.setTenantId(SecurityUtils.getCustomerId());
        }
        return purchaseContractMapper.selectPurchaseContractList(query);
    }

    @Override
    public List<PurchaseContractReportDetail> selectReportDetailList(PurchaseContract query) {
        if (query != null && StringUtils.isEmpty(query.getTenantId())
            && StringUtils.isNotEmpty(SecurityUtils.getCustomerId())) {
            query.setTenantId(SecurityUtils.getCustomerId());
        }
        return purchaseContractMapper.selectReportDetailList(query);
    }

    @Override
    public List<PurchaseContract> selectReportSummaryList(PurchaseContract query) {
        if (query != null && StringUtils.isEmpty(query.getTenantId())
            && StringUtils.isNotEmpty(SecurityUtils.getCustomerId())) {
            query.setTenantId(SecurityUtils.getCustomerId());
        }
        return purchaseContractMapper.selectReportSummaryList(query);
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public PurchaseContract insertPurchaseContract(PurchaseContract bill) {
        validateForSave(bill);
        String uid = SecurityUtils.getUserIdStr();
        Date now = DateUtils.getNowDate();
        String tenantId = StringUtils.isNotEmpty(bill.getTenantId())
            ? bill.getTenantId()
            : SecurityUtils.requiredScopedTenantIdForSql();
        String nick = currentNickName();

        bill.setTenantId(tenantId);
        bill.setDelFlag("0");
        bill.setBillStatus("0");
        bill.setCreateBy(uid);
        bill.setCreateByName(nick);
        bill.setCreateTime(now);
        bill.setUpdateBy(uid);
        bill.setUpdateByName(nick);
        bill.setUpdateTime(now);
        if (bill.getBillDate() == null) {
            bill.setBillDate(now);
        }

        int rows = 0;
        DuplicateKeyException lastDup = null;
        for (int i = 0; i < BILL_NO_RETRY; i++) {
            bill.setBillNo(nextBillNo());
            try {
                rows = purchaseContractMapper.insertPurchaseContract(bill);
                lastDup = null;
                break;
            } catch (DuplicateKeyException ex) {
                lastDup = ex;
            }
        }
        if (lastDup != null || rows <= 0 || bill.getId() == null) {
            throw new ServiceException("合同单号生成冲突，请重试保存");
        }
        insertEntries(bill, uid, nick, now, tenantId);
        bill.setEntryList(purchaseContractMapper.selectEntryListByParentId(bill.getId()));
        return bill;
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public int updatePurchaseContract(PurchaseContract bill) {
        if (bill == null || bill.getId() == null) {
            throw new ServiceException("合同不存在");
        }
        PurchaseContract existing = purchaseContractMapper.selectPurchaseContractById(bill.getId());
        if (existing == null) {
            throw new ServiceException("合同不存在");
        }
        SecurityUtils.ensureTenantAccess(existing.getTenantId());
        if ("2".equals(String.valueOf(existing.getBillStatus()))) {
            throw new ServiceException("已审核合同不可修改：" + existing.getBillNo());
        }
        validateForSave(bill);
        String uid = SecurityUtils.getUserIdStr();
        String nick = currentNickName();
        Date now = DateUtils.getNowDate();
        bill.setUpdateBy(uid);
        bill.setUpdateByName(nick);
        bill.setUpdateTime(now);
        // 修改保存后回到未提交，需重新提交审核
        bill.setBillStatus("0");
        bill.setBillNo(existing.getBillNo());
        int rows = purchaseContractMapper.updatePurchaseContract(bill);
        purchaseContractMapper.deleteEntryByParentId(bill.getId(), uid);
        bill.setBillNo(existing.getBillNo());
        insertEntries(bill, uid, nick, now, existing.getTenantId());
        return rows;
    }

    @Override
    public int updateContractPdf(Long id, String pdfFileName, String pdfFilePath) {
        if (id == null) {
            throw new ServiceException("合同不存在");
        }
        if (StringUtils.isEmpty(pdfFilePath)) {
            throw new ServiceException("请上传合同 PDF 文件");
        }
        String pathLower = pdfFilePath.toLowerCase();
        String nameLower = pdfFileName == null ? "" : pdfFileName.toLowerCase();
        if (!pathLower.endsWith(".pdf") && !nameLower.endsWith(".pdf")) {
            throw new ServiceException("合同附件仅支持 PDF 格式");
        }
        PurchaseContract existing = purchaseContractMapper.selectPurchaseContractById(id);
        if (existing == null) {
            throw new ServiceException("合同不存在");
        }
        SecurityUtils.ensureTenantAccess(existing.getTenantId());
        if (!"0".equals(String.valueOf(existing.getBillStatus()))) {
            throw new ServiceException("仅未提交状态可上传合同 PDF：" + existing.getBillNo());
        }
        String name = StringUtils.isEmpty(pdfFileName) ? "contract.pdf" : pdfFileName.trim();
        String path = pdfFilePath.trim();
        JSONArray files = parsePdfFiles(existing);
        boolean existsPath = false;
        for (int i = 0; i < files.size(); i++) {
            JSONObject item = files.getJSONObject(i);
            if (item != null && path.equals(item.getString("filePath"))) {
                existsPath = true;
                item.put("fileName", name);
                break;
            }
        }
        if (!existsPath) {
            JSONObject item = new JSONObject();
            item.put("fileName", name);
            item.put("filePath", path);
            files.add(item);
        }
        PurchaseContract upd = new PurchaseContract();
        upd.setId(id);
        upd.setPdfFileName(name);
        upd.setPdfFilePath(path);
        upd.setPdfFiles(files.toJSONString());
        upd.setUpdateBy(SecurityUtils.getUserIdStr());
        upd.setUpdateByName(currentNickName());
        upd.setUpdateTime(DateUtils.getNowDate());
        return purchaseContractMapper.updateContractPdf(upd);
    }

    @Override
    public int removeContractPdf(Long id, String pdfFilePath) {
        if (id == null) {
            throw new ServiceException("合同不存在");
        }
        if (StringUtils.isEmpty(pdfFilePath)) {
            throw new ServiceException("请指定要删除的 PDF 文件");
        }
        PurchaseContract existing = purchaseContractMapper.selectPurchaseContractById(id);
        if (existing == null) {
            throw new ServiceException("合同不存在");
        }
        SecurityUtils.ensureTenantAccess(existing.getTenantId());
        if (!"0".equals(String.valueOf(existing.getBillStatus()))) {
            throw new ServiceException("仅未提交状态可删除合同 PDF：" + existing.getBillNo());
        }
        String path = pdfFilePath.trim();
        JSONArray files = parsePdfFiles(existing);
        JSONArray next = new JSONArray();
        boolean removed = false;
        for (int i = 0; i < files.size(); i++) {
            JSONObject item = files.getJSONObject(i);
            if (item == null) {
                continue;
            }
            String itemPath = item.getString("filePath");
            if (!removed && path.equals(itemPath)) {
                removed = true;
                continue;
            }
            next.add(item);
        }
        if (!removed) {
            throw new ServiceException("未找到要删除的 PDF 附件");
        }
        PurchaseContract upd = new PurchaseContract();
        upd.setId(id);
        if (next.isEmpty()) {
            upd.setPdfFileName("");
            upd.setPdfFilePath("");
            upd.setPdfFiles("[]");
        } else {
            JSONObject last = next.getJSONObject(next.size() - 1);
            upd.setPdfFileName(last == null || StringUtils.isEmpty(last.getString("fileName"))
                ? "contract.pdf" : last.getString("fileName"));
            upd.setPdfFilePath(last == null ? "" : last.getString("filePath"));
            upd.setPdfFiles(next.toJSONString());
        }
        upd.setUpdateBy(SecurityUtils.getUserIdStr());
        upd.setUpdateByName(currentNickName());
        upd.setUpdateTime(DateUtils.getNowDate());
        return purchaseContractMapper.updateContractPdf(upd);
    }

    private JSONArray parsePdfFiles(PurchaseContract bill) {
        JSONArray files = new JSONArray();
        if (bill == null) {
            return files;
        }
        if (StringUtils.isNotEmpty(bill.getPdfFiles())) {
            try {
                JSONArray arr = JSON.parseArray(bill.getPdfFiles());
                if (arr != null) {
                    files = arr;
                }
            } catch (Exception ignored) {
                // ignore broken json, rebuild from single fields
            }
        }
        if (files.isEmpty() && StringUtils.isNotEmpty(bill.getPdfFilePath())) {
            JSONObject item = new JSONObject();
            item.put("fileName", StringUtils.isEmpty(bill.getPdfFileName()) ? "contract.pdf" : bill.getPdfFileName());
            item.put("filePath", bill.getPdfFilePath());
            files.add(item);
        }
        return files;
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public int submitPurchaseContractByIds(Long[] ids) {
        if (ids == null || ids.length == 0) {
            throw new ServiceException("请选择要提交的合同");
        }
        String uid = SecurityUtils.getUserIdStr();
        String nick = currentNickName();
        Date now = DateUtils.getNowDate();
        int count = 0;
        for (Long id : ids) {
            PurchaseContract existing = purchaseContractMapper.selectPurchaseContractById(id);
            if (existing == null) {
                throw new ServiceException("合同不存在");
            }
            SecurityUtils.ensureTenantAccess(existing.getTenantId());
            if (!"0".equals(String.valueOf(existing.getBillStatus()))) {
                throw new ServiceException("只能提交未提交状态的单据：" + existing.getBillNo());
            }
            PurchaseContract upd = new PurchaseContract();
            upd.setId(id);
            upd.setBillStatus("1");
            upd.setUpdateBy(uid);
            upd.setUpdateByName(nick);
            upd.setUpdateTime(now);
            count += purchaseContractMapper.updateBillStatus(upd);
        }
        return count;
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public int auditPurchaseContractByIds(Long[] ids) {
        if (ids == null || ids.length == 0) {
            throw new ServiceException("请选择要审批的合同");
        }
        String uid = SecurityUtils.getUserIdStr();
        String nick = currentNickName();
        Date now = DateUtils.getNowDate();
        int count = 0;
        for (Long id : ids) {
            PurchaseContract existing = purchaseContractMapper.selectPurchaseContractById(id);
            if (existing == null) {
                throw new ServiceException("合同不存在");
            }
            SecurityUtils.ensureTenantAccess(existing.getTenantId());
            if (!"1".equals(String.valueOf(existing.getBillStatus()))) {
                throw new ServiceException("只能审批未审核状态的单据：" + existing.getBillNo());
            }
            PurchaseContract upd = new PurchaseContract();
            upd.setId(id);
            upd.setBillStatus("2");
            upd.setAuditBy(uid);
            upd.setAuditByName(nick);
            upd.setAuditDate(now);
            upd.setUpdateBy(uid);
            upd.setUpdateByName(nick);
            upd.setUpdateTime(now);
            count += purchaseContractMapper.updateBillStatus(upd);
        }
        return count;
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public int deletePurchaseContractByIds(Long[] ids) {
        if (ids == null || ids.length == 0) {
            throw new ServiceException("请选择要删除的合同");
        }
        String uid = SecurityUtils.getUserIdStr();
        int count = 0;
        for (Long id : ids) {
            PurchaseContract existing = purchaseContractMapper.selectPurchaseContractById(id);
            if (existing == null) {
                continue;
            }
            SecurityUtils.ensureTenantAccess(existing.getTenantId());
            if ("2".equals(String.valueOf(existing.getBillStatus()))) {
                throw new ServiceException("已审核合同不可删除：" + existing.getBillNo());
            }
            purchaseContractMapper.deleteEntryByParentId(id, uid);
            count += purchaseContractMapper.deletePurchaseContractById(id, uid);
        }
        return count;
    }

    private String nextBillNo() {
        synchronized (HT_BILL_NO_LOCK) {
            String date = FillRuleUtil.getDateNum();
            String maxNum = purchaseContractMapper.selectMaxBillNo(date);
            return FillRuleUtil.getNumber(BILL_PREFIX, maxNum, date);
        }
    }

    private void validateForSave(PurchaseContract bill) {
        if (bill == null) {
            throw new ServiceException("合同数据不能为空");
        }
        if (bill.getSupplierId() == null) {
            throw new ServiceException("请选择供应商");
        }
        if (StringUtils.isEmpty(bill.getContractNo())) {
            throw new ServiceException("请填写合同编号");
        }
        if (bill.getContractAmt() == null) {
            throw new ServiceException("请填写合同金额");
        }
        if (bill.getContractAmt().compareTo(BigDecimal.ZERO) < 0) {
            throw new ServiceException("合同金额不能小于0");
        }
        if (bill.getContractStartDate() == null) {
            throw new ServiceException("请选择合同开始日期");
        }
        if (bill.getContractEndDate() == null) {
            throw new ServiceException("请选择合同结束日期");
        }
        if (bill.getContractEndDate().before(bill.getContractStartDate())) {
            throw new ServiceException("合同结束日期不能早于开始日期");
        }
        List<PurchaseContractEntry> entries = bill.getEntryList();
        if (entries == null || entries.isEmpty()) {
            throw new ServiceException("请添加合同明细");
        }
        for (PurchaseContractEntry e : entries) {
            if (e == null || e.getMaterialId() == null) {
                throw new ServiceException("明细耗材不能为空");
            }
        }
    }

    private void insertEntries(PurchaseContract bill, String uid, String nick, Date now, String tenantId) {
        List<PurchaseContractEntry> src = bill.getEntryList();
        List<PurchaseContractEntry> list = new ArrayList<>();
        int line = 1;
        for (PurchaseContractEntry e : src) {
            if (e == null || e.getMaterialId() == null) {
                continue;
            }
            e.setId(null);
            e.setParentId(bill.getId());
            e.setBillNo(bill.getBillNo());
            e.setLineNo(line++);
            e.setDelFlag("0");
            e.setTenantId(tenantId);
            e.setCreateBy(uid);
            e.setCreateByName(nick);
            e.setCreateTime(now);
            list.add(e);
        }
        if (list.isEmpty()) {
            throw new ServiceException("请添加合同明细");
        }
        purchaseContractMapper.batchInsertEntry(list);
    }

    private String currentNickName() {
        try {
            LoginUser loginUser = SecurityUtils.getLoginUser();
            if (loginUser != null && loginUser.getUser() != null) {
                if (StringUtils.isNotEmpty(loginUser.getUser().getNickName())) {
                    return loginUser.getUser().getNickName();
                }
                if (StringUtils.isNotEmpty(loginUser.getUser().getUserName())) {
                    return loginUser.getUser().getUserName();
                }
            }
        } catch (Exception ignored) {
            // ignore
        }
        return SecurityUtils.getUsername();
    }
}
