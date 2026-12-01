package com.ruoyi.kingdee.service;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ruoyi.kingdee.config.KingdeeProperties;
import com.ruoyi.kingdee.constant.PurReceiveSchema;
import com.ruoyi.kingdee.domain.CgEntryAttachment;
import com.ruoyi.kingdee.domain.CgShEntryAttach;
import com.ruoyi.kingdee.domain.PurRecBill;
import com.ruoyi.kingdee.domain.PurRecBillEntry;
import com.ruoyi.kingdee.domain.PurRecBillEntryL;
import com.ruoyi.kingdee.domain.PurRecBillEntryLk;
import com.ruoyi.kingdee.domain.PurRecBillEntryR;
import com.ruoyi.kingdee.domain.PurRecBillF;
import com.ruoyi.kingdee.domain.PurRecBillL;
import com.ruoyi.kingdee.domain.PurRecBillLk;
import com.ruoyi.kingdee.domain.PurRecBillTc;
import com.ruoyi.kingdee.domain.PurRecBillWb;
import com.ruoyi.kingdee.domain.ReceivingBoxEntry;
import com.ruoyi.kingdee.dto.PurReceiveQuery;
import com.ruoyi.kingdee.mapper.receive.PurReceiveMapper;
import com.ruoyi.kingdee.mapper.receivenotice.ReceivenoticeMapper;
import com.ruoyi.kingdee.service.support.BatchAssembler;
import com.ruoyi.kingdee.service.support.DossierAssembler;
import com.ruoyi.kingdee.util.BillNos;
import com.ruoyi.kingdee.util.QuerySupport;
import com.ruoyi.kingdee.util.RowUtils;
import com.ruoyi.kingdee.vo.BatchResultVO;
import com.ruoyi.kingdee.vo.BatchTotalsVO;
import com.ruoyi.kingdee.vo.DossierResultVO;
import com.ruoyi.kingdee.vo.EntryExtVO;
import com.ruoyi.kingdee.vo.EntryStatsVO;
import com.ruoyi.kingdee.vo.PurReceiveAttachVO;
import com.ruoyi.kingdee.vo.PurReceiveDossierVO;
import com.ruoyi.kingdee.vo.PurReceiveEntryVO;
import com.ruoyi.kingdee.vo.PurReceiveSummaryVO;
import com.ruoyi.kingdee.vo.TableDefVO;
import com.ruoyi.kingdee.vo.TableSectionVO;
import org.apache.ibatis.session.RowBounds;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

/**
 * 采购收货单查询：按 fid → fentryid → fdetailid 三层关联键逐表取数并组装档案。
 *
 * <p>查询结果全部使用 VO；每行数据库数据仍由 domain 实体承载，
 * 避免一对多 JOIN 造成明细行重复展开。</p>
 */
@DS("scm")
@Service
public class PurReceiveService {

    private static final Logger log = LoggerFactory.getLogger(PurReceiveService.class);

    private final PurReceiveMapper mapper;
    private final ReceivenoticeMapper receiveNoticeMapper;
    private final KingdeeProperties properties;
    private final Environment environment;

    public PurReceiveService(PurReceiveMapper mapper, ReceivenoticeMapper receiveNoticeMapper,
                             KingdeeProperties properties, Environment environment) {
        this.mapper = mapper;
        this.receiveNoticeMapper = receiveNoticeMapper;
        this.properties = properties;
        this.environment = environment;
    }

    /**
     * 统一查询入口：前端原样传入单号，后端负责拆分、收货通知单号映射与单/批量路由。
     */
    public BatchResultVO queryByCondition(PurReceiveQuery query) {
        List<String> warnings = new ArrayList<>();
        List<String> billNos = resolveBillNos(query, warnings);

        BatchResultVO batch = queryBatch(String.join(",", billNos));
        if (!warnings.isEmpty()) {
            for (DossierResultVO item : batch.getItems()) {
                List<String> itemWarnings = item.getWarnings() == null
                        ? new ArrayList<String>() : new ArrayList<String>(item.getWarnings());
                itemWarnings.addAll(warnings);
                item.setWarnings(itemWarnings);
            }
        }
        return batch;
    }

    /** 供导出复用：把查询条件解析成采购收货单号列表。 */
    public List<String> resolveBillNos(PurReceiveQuery query) {
        return resolveBillNos(query, new ArrayList<String>());
    }

    private List<String> resolveBillNos(PurReceiveQuery query, List<String> warnings) {
        LinkedHashSet<String> billNos = new LinkedHashSet<>();

        String batchNos = query.batchNos();
        if (batchNos != null) {
            billNos.addAll(BillNos.parse(batchNos));
        } else {
            String billNo = QuerySupport.trimToNull(query.getBillNo());
            if (billNo != null) {
                BillNos.validate(billNo);
                billNos.add(billNo);
            }
        }

        String receiveNoticeBillNo = QuerySupport.trimToNull(query.getReceiveNoticeBillNo());
        if (receiveNoticeBillNo != null) {
            for (String noticeNo : BillNos.parse(receiveNoticeBillNo)) {
                BillNos.validate(noticeNo);
                List<PurRecBill> rows = QuerySupport.safe(PurReceiveSchema.BILL,
                        () -> receiveNoticeMapper.selectPurRecBillByFbillno(noticeNo), warnings, log);
                if (rows.isEmpty()) {
                    warnings.add("未找到收货通知单号 " + noticeNo + " 对应的采购收货单");
                }
                for (PurRecBill row : rows) {
                    String mappedNo = QuerySupport.trimToNull(row.getFbillno());
                    if (mappedNo != null) {
                        billNos.add(mappedNo);
                    }
                }
            }
        }

        if (billNos.isEmpty()) {
            throw new IllegalArgumentException("请输入采购收货单号或者收货通知单号");
        }
        return new ArrayList<String>(billNos);
    }

    /**
     * 兼容内部调用的简化入口；Controller 统一使用 {@link #query(PurReceiveQuery)}。
     */
    public PurReceiveDossierVO query(String billNo) {
        PurReceiveQuery query = new PurReceiveQuery();
        query.setBillNo(billNo);
        return query(query);
    }

    /**
     * 按单据编号查询整张收货单的关联数据。
     */
    public PurReceiveDossierVO query(PurReceiveQuery query) {
        long start = System.currentTimeMillis();
        List<String> warnings = new ArrayList<>();
        PurReceiveDossierVO result = new PurReceiveDossierVO();

        String no = QuerySupport.trimToNull(query.getBillNo());
        if (no == null) {
            throw new IllegalArgumentException("请输入采购收货单号");
        }
        BillNos.validate(no);

        List<PurRecBill> bills = QuerySupport.safe(PurReceiveSchema.BILL, () -> mapper.selectPage(
                new Page<PurRecBill>(1, properties.getMaxCandidates(), false),
                new QueryWrapper<PurRecBill>().eq("fbillno", no)).getRecords(), warnings, log);

        if (bills.isEmpty()) {
            result.setMessage("未找到单据编号为 " + no + " 的采购收货单");
        } else {
            if (bills.size() > 1) {
                warnings.add("同一单据编号存在 " + bills.size() + " 条记录，默认展示第一条");
            }
            buildDossier(bills.get(0), result, warnings);
        }
        DossierAssembler.finish(result, start, warnings, environment, PurReceiveSchema.tableDefs().size());
        return result;
    }

    /**
     * 批量查询：单号以中英文逗号分隔，逐个复用单号查询逻辑。
     */
    public BatchResultVO queryBatch(String billNos) {
        List<String> numbers = BillNos.parse(billNos);
        if (numbers.isEmpty()) {
            throw new IllegalArgumentException("请输入采购收货单号，多个单号用逗号分隔");
        }
        if (numbers.size() > properties.getMaxBatchBills()) {
            throw new IllegalArgumentException("单次最多查询 " + properties.getMaxBatchBills() + " 个单号");
        }

        List<PurReceiveDossierVO> items = new ArrayList<>();
        for (String no : numbers) {
            PurReceiveDossierVO item;
            try {
                item = query(no);
                if (item.getBillNo() == null) {
                    item.setBillNo(no);
                }
            } catch (RuntimeException e) {
                item = errorItem(no, e.getMessage());
            }
            items.add(item);
        }

        BatchTotalsVO totals = new BatchTotalsVO();
        for (PurReceiveDossierVO item : items) {
            if (item.isFound() && item.getSummary() != null) {
                totals.setEntryCount(totals.getEntryCount() + item.getSummary().getEntryCount());
                totals.setBoxCount(totals.getBoxCount() + item.getSummary().getBoxCount());
                totals.setAttachCount((totals.getAttachCount() == null ? 0L : totals.getAttachCount())
                        + item.getSummary().getAttachCount());
                totals.setFileCount((totals.getFileCount() == null ? 0L : totals.getFileCount())
                        + item.getSummary().getFileCount());
            }
        }
        return BatchAssembler.build(items, totals, "demo");
    }

    /**
     * 构造单项查询失败结果，保持批量结果结构一致。
     */
    private PurReceiveDossierVO errorItem(String billNo, String message) {
        PurReceiveDossierVO item = new PurReceiveDossierVO();
        item.setBillNo(billNo);
        item.setMessage(message);
        item.setError(Boolean.TRUE);
        return item;
    }

    /**
     * 逐表查询并组装一个完整档案。
     */
    private void buildDossier(PurRecBill bill, PurReceiveDossierVO result, List<String> warnings) {
        final Object fid = bill.getFid();

        List<PurRecBillL> billL = QuerySupport.safe(PurReceiveSchema.BILL_L, () -> mapper.selectBillL(fid, bounds()), warnings, log);
        List<PurRecBillLk> billLk = QuerySupport.safe(PurReceiveSchema.BILL_LK, () -> mapper.selectBillLk(fid, bounds()), warnings, log);
        List<PurRecBillTc> billTc = QuerySupport.safe(PurReceiveSchema.BILL_TC, () -> mapper.selectBillTc(fid, bounds()), warnings, log);
        List<PurRecBillWb> billWb = QuerySupport.safe(PurReceiveSchema.BILL_WB, () -> mapper.selectBillWb(fid, bounds()), warnings, log);
        List<PurRecBillF> billF = QuerySupport.safe(PurReceiveSchema.BILL_F, () -> mapper.selectBillF(fid, bounds()), warnings, log);
        List<PurRecBillEntry> entries = QuerySupport.safe(PurReceiveSchema.ENTRY, () -> mapper.selectEntries(fid, bounds()), warnings, log);

        List<Object> entryIds = RowUtils.distinctValues(entries, PurRecBillEntry::getFentryid);
        List<PurRecBillEntryL> entryL = QuerySupport.queryByKeys(PurReceiveSchema.ENTRY_L, entryIds, mapper::selectEntryL, warnings, log, properties.getInClauseBatchSize(), properties.getMaxRowsPerTable());
        List<PurRecBillEntryR> entryR = QuerySupport.queryByKeys(PurReceiveSchema.ENTRY_R, entryIds, mapper::selectEntryR, warnings, log, properties.getInClauseBatchSize(), properties.getMaxRowsPerTable());
        List<PurRecBillEntryLk> entryLk = QuerySupport.queryByKeys(PurReceiveSchema.ENTRY_LK, entryIds, mapper::selectEntryLk, warnings, log, properties.getInClauseBatchSize(), properties.getMaxRowsPerTable());
        List<ReceivingBoxEntry> boxes = QuerySupport.queryByKeys(PurReceiveSchema.BOX, entryIds, mapper::selectBoxes, warnings, log, properties.getInClauseBatchSize(), properties.getMaxRowsPerTable());
        List<CgShEntryAttach> attach = QuerySupport.queryByKeys(PurReceiveSchema.ATTACH, entryIds, mapper::selectAttachList, warnings, log, properties.getInClauseBatchSize(), properties.getMaxRowsPerTable());

        List<Object> detailIds = RowUtils.distinctValues(attach, CgShEntryAttach::getFdetailid);
        List<CgEntryAttachment> attachFiles = QuerySupport.queryByKeys(PurReceiveSchema.ATTACH_FILE, detailIds, mapper::selectAttachFiles, warnings, log, properties.getInClauseBatchSize(), properties.getMaxRowsPerTable());

        Map<String, TableSectionVO> tables = new LinkedHashMap<>();
        putSection(tables, def(PurReceiveSchema.BILL), Collections.singletonList(bill), PurRecBill.class);
        putSection(tables, def(PurReceiveSchema.BILL_L), billL, PurRecBillL.class);
        putSection(tables, def(PurReceiveSchema.BILL_LK), billLk, PurRecBillLk.class);
        putSection(tables, def(PurReceiveSchema.BILL_TC), billTc, PurRecBillTc.class);
        putSection(tables, def(PurReceiveSchema.BILL_WB), billWb, PurRecBillWb.class);
        putSection(tables, def(PurReceiveSchema.BILL_F), billF, PurRecBillF.class);
        putSection(tables, def(PurReceiveSchema.ENTRY), entries, PurRecBillEntry.class);
        putSection(tables, def(PurReceiveSchema.ENTRY_L), entryL, PurRecBillEntryL.class);
        putSection(tables, def(PurReceiveSchema.ENTRY_R), entryR, PurRecBillEntryR.class);
        putSection(tables, def(PurReceiveSchema.ENTRY_LK), entryLk, PurRecBillEntryLk.class);
        putSection(tables, def(PurReceiveSchema.BOX), boxes, ReceivingBoxEntry.class);
        putSection(tables, def(PurReceiveSchema.ATTACH), attach, CgShEntryAttach.class);
        putSection(tables, def(PurReceiveSchema.ATTACH_FILE), attachFiles, CgEntryAttachment.class);

        Map<String, List<PurRecBillEntryL>> entryLGroup = RowUtils.groupBy(entryL, PurRecBillEntryL::getFentryid);
        Map<String, List<PurRecBillEntryR>> entryRGroup = RowUtils.groupBy(entryR, PurRecBillEntryR::getFentryid);
        Map<String, List<PurRecBillEntryLk>> entryLkGroup = RowUtils.groupBy(entryLk, PurRecBillEntryLk::getFentryid);
        Map<String, List<ReceivingBoxEntry>> boxGroup = RowUtils.groupBy(boxes, ReceivingBoxEntry::getFentryid);
        Map<String, List<CgShEntryAttach>> attachGroup = RowUtils.groupBy(attach, CgShEntryAttach::getFentryid);
        Map<String, List<CgEntryAttachment>> fileGroup = RowUtils.groupBy(attachFiles, CgEntryAttachment::getFdetailid);

        List<PurReceiveEntryVO> items = new ArrayList<>();
        int boxCount = 0;
        int attachCount = 0;
        int fileCount = 0;
        for (PurRecBillEntry entryRow : entries) {
            String key = RowUtils.keyOf(entryRow.getFentryid());
            EntryExtVO ext = new EntryExtVO();
            ext.put(PurReceiveSchema.ENTRY_L, QuerySupport.rowsOf(entryLGroup, key));
            ext.put(PurReceiveSchema.ENTRY_R, QuerySupport.rowsOf(entryRGroup, key));
            ext.put(PurReceiveSchema.ENTRY_LK, QuerySupport.rowsOf(entryLkGroup, key));

            List<ReceivingBoxEntry> entryBoxes = QuerySupport.rowsOf(boxGroup, key);
            List<PurReceiveAttachVO> attachItems = new ArrayList<>();
            int entryFileCount = 0;
            for (CgShEntryAttach attachRow : QuerySupport.rowsOf(attachGroup, key)) {
                String detailKey = RowUtils.keyOf(attachRow.getFdetailid());
                List<CgEntryAttachment> files = QuerySupport.rowsOf(fileGroup, detailKey);
                PurReceiveAttachVO attachItem = new PurReceiveAttachVO();
                attachItem.setFdetailid(detailKey);
                attachItem.setRow(attachRow);
                attachItem.setFiles(files);
                attachItems.add(attachItem);
                entryFileCount += files.size();
            }

            EntryStatsVO stats = new EntryStatsVO();
            stats.setBoxes(entryBoxes.size());
            stats.setAttachments(attachItems.size());
            stats.setFiles(entryFileCount);

            PurReceiveEntryVO item = new PurReceiveEntryVO();
            item.setFentryid(key);
            item.setFseq(entryRow.getFseq() instanceof Number
                    ? ((Number) entryRow.getFseq()).intValue() : null);
            item.setRow(entryRow);
            item.setExt(ext);
            item.setBoxes(entryBoxes);
            item.setAttachList(attachItems);
            item.setStats(stats);
            items.add(item);

            boxCount += entryBoxes.size();
            attachCount += attachItems.size();
            fileCount += entryFileCount;
        }

        PurReceiveSummaryVO summary = new PurReceiveSummaryVO();
        summary.setEntryCount(entries.size());
        summary.setBoxCount(boxCount);
        summary.setAttachCount(attachCount);
        summary.setFileCount(fileCount);
        summary.setTableCount(tables.size());
        summary.setNonEmptyTableCount(DossierAssembler.countNonEmpty(tables));

        result.setFound(true);
        result.setBillNo(text(bill.getFbillno()));
        result.setFid(RowUtils.keyOf(fid));
        result.setBill(bill);
        result.setTables(tables);
        result.setEntries(items);
        result.setSummary(summary);
    }

    /**
     * 把 Schema 中的表定义转换为业务 VO。
     */
    private TableDefVO def(String tableName) {
        return PurReceiveSchema.tableDef(tableName).toVO();
    }

    /**
     * 按表定义构造数据块，避免手工拼 count/columns/rows 等动态 key。
     */
    private void putSection(Map<String, TableSectionVO> tables,
                            TableDefVO def, List<?> rows, Class<?> entityType) {
        TableSectionVO section = DossierAssembler.section(def, rows, entityType, properties.getMaxRowsPerTable());
        tables.put(def.getName(), section);
    }

    private String text(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private RowBounds bounds() {
        return bounds(properties.getMaxRowsPerTable());
    }

    private RowBounds bounds(int limit) {
        return QuerySupport.bounds(limit);
    }
}
