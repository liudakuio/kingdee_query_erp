package com.ruoyi.kingdee.service;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ruoyi.kingdee.config.KingdeeProperties;
import com.ruoyi.kingdee.constant.VehiclePlanSchema;
import com.ruoyi.kingdee.domain.ContainerEntry;
import com.ruoyi.kingdee.domain.Subentryentity;
import com.ruoyi.kingdee.domain.VehicleEntry;
import com.ruoyi.kingdee.domain.VehiclePlan;
import com.ruoyi.kingdee.domain.VehiclePlanTc;
import com.ruoyi.kingdee.dto.BillQuery;
import com.ruoyi.kingdee.mapper.receivenotice.ReceivenoticeMapper;
import com.ruoyi.kingdee.mapper.vehicleplan.VehiclePlanMapper;
import com.ruoyi.kingdee.service.support.BatchAssembler;
import com.ruoyi.kingdee.service.support.DossierAssembler;
import com.ruoyi.kingdee.util.BillNos;
import com.ruoyi.kingdee.util.QuerySupport;
import com.ruoyi.kingdee.util.RowUtils;
import com.ruoyi.kingdee.vo.BatchResultVO;
import com.ruoyi.kingdee.vo.BatchTotalsVO;
import com.ruoyi.kingdee.vo.EntryExtVO;
import com.ruoyi.kingdee.vo.EntryStatsVO;
import com.ruoyi.kingdee.vo.TableDefVO;
import com.ruoyi.kingdee.vo.TableSectionVO;
import com.ruoyi.kingdee.vo.VehiclePlanDossierVO;
import com.ruoyi.kingdee.vo.VehiclePlanEntryVO;
import com.ruoyi.kingdee.vo.VehiclePlanSummaryVO;
import org.apache.ibatis.session.RowBounds;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 采购车辆计划查询：按 fid（主表 → 物料信息/车辆明细 → 箱件信息）逐层查询并组装档案。
 *
 * <p>与物流单、收货单共用 DossierAssembler / QuerySupport，但不共享业务 Map 协议。</p>
 */
@DS("de")
@Service
public class VehiclePlanService {

    private static final Logger log = LoggerFactory.getLogger(VehiclePlanService.class);

    private final VehiclePlanMapper mapper;
    private final KingdeeProperties properties;
    private final ReceivenoticeMapper receivenoticeMapper;
    private final Environment environment;

    public VehiclePlanService(VehiclePlanMapper mapper, KingdeeProperties properties, Environment environment, ReceivenoticeMapper receivenoticeMapper) {
        this.mapper = mapper;
        this.properties = properties;
        this.receivenoticeMapper = receivenoticeMapper;
        this.environment = environment;
    }

    /**
     * 统一查询入口：前端原样传入单号，后端负责拆分与单/批量路由。
     */
    public BatchResultVO queryByCondition(String billNo, String receiveNoticeBillNo) {
        List<String> billNos = resolveNoticeBillNos(receiveNoticeBillNo);
        billNos = BillNos.addBillNos(billNos, billNo);
        if (billNos.isEmpty()) {
            throw new IllegalArgumentException("请输入采购车辆计划单号或者收货通知单号");
        }
        return queryBatch(String.join(",", billNos));
    }

    /**
     * 供导出复用：把查询条件解析成单号列表。
     */
    public List<String> resolveBillNos(BillQuery query) {
        List<String> billNos = resolveNoticeBillNos(query.getReceiveNoticeBillNo());

        String batchNos = query.batchNos();
        if (batchNos == null) {
            batchNos = QuerySupport.trimToNull(query.getBillNo());
        }
        billNos = BillNos.addBillNos(billNos, batchNos);
        if (billNos.isEmpty()) {
            throw new IllegalArgumentException("请输入采购车辆计划单号或者收货通知单号");
        }
        return billNos;
    }

    private List<String> resolveNoticeBillNos(String receiveNoticeBillNo) {
        List<String> billNos = new ArrayList<String>();
        String noticeNoText = QuerySupport.trimToNull(receiveNoticeBillNo);
        if (noticeNoText == null) {
            return billNos;
        }

        List<String> noticeNos = BillNos.parse(noticeNoText);
        if (noticeNos.isEmpty()) {
            return billNos;
        }
        for (String noticeNo : noticeNos) {
            BillNos.validate(noticeNo);
        }
        List<VehiclePlan> rows = receivenoticeMapper.selectVehiclePlanByFbillno(noticeNos);
        for (VehiclePlan row : rows) {
            String mappedNo = QuerySupport.trimToNull(row.getFbillno());
            if (mappedNo != null) {
                billNos.add(mappedNo);
            }
        }
        return billNos;
    }

    /**
     * 兼容内部调用的简化入口；Controller 统一使用 {@link #query(BillQuery)}。
     */
    public VehiclePlanDossierVO query(String billNo) {
        BillQuery query = new BillQuery();
        query.setBillNo(billNo);
        return query(query);
    }

    /**
     * 按单据编号查询整张采购车辆计划档案。
     */
    public VehiclePlanDossierVO query(BillQuery query) {
        long start = System.currentTimeMillis();
        List<String> warnings = new ArrayList<>();
        VehiclePlanDossierVO result = new VehiclePlanDossierVO();

        String no = QuerySupport.trimToNull(query.getBillNo());
        if (no == null) {
            throw new IllegalArgumentException("请输入采购车辆计划单号");
        }
        BillNos.validate(no);

        List<VehiclePlan> plans = QuerySupport.safe(VehiclePlanSchema.PLAN, () -> mapper.selectPage(
                new Page<VehiclePlan>(1, properties.getMaxCandidates(), false),
                new QueryWrapper<VehiclePlan>().eq("fbillno", no)).getRecords(), warnings, log);

        if (plans.isEmpty()) {
            result.setMessage("未找到单据编号为 " + no + " 的采购车辆计划");
        } else {
            if (plans.size() > 1) {
                warnings.add("同一单据编号存在 " + plans.size() + " 条记录，默认展示第一条");
            }
            buildDossier(plans.get(0), result, warnings);
        }
        DossierAssembler.finish(result, start, warnings, environment, VehiclePlanSchema.tableDefs().size());
        return result;
    }

    /**
     * 批量查询：单号以中英文逗号分隔，返回批次汇总对象 + 每个单据的完整档案。
     */
    public BatchResultVO queryBatch(String billNos) {
        List<String> numbers = BillNos.parse(billNos);
        if (numbers.isEmpty()) {
            throw new IllegalArgumentException("请输入采购车辆计划单号，多个单号用逗号分隔");
        }
        if (numbers.size() > properties.getMaxBatchBills()) {
            throw new IllegalArgumentException("单次最多查询 " + properties.getMaxBatchBills() + " 个单号");
        }

        List<VehiclePlanDossierVO> items = new ArrayList<>();
        for (String no : numbers) {
            VehiclePlanDossierVO item;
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
        for (VehiclePlanDossierVO item : items) {
            if (item.isFound() && item.getSummary() != null) {
                totals.setEntryCount(totals.getEntryCount() + item.getSummary().getEntryCount());
                totals.setBoxCount(totals.getBoxCount() + item.getSummary().getBoxCount());
                totals.setVehicleCount((totals.getVehicleCount() == null ? 0L : totals.getVehicleCount())
                        + item.getSummary().getVehicleCount());
            }
        }
        return BatchAssembler.build(items, totals, "demo");
    }

    /**
     * 构造单项查询失败结果，保持批量结果结构一致。
     */
    private VehiclePlanDossierVO errorItem(String billNo, String message) {
        VehiclePlanDossierVO item = new VehiclePlanDossierVO();
        item.setBillNo(billNo);
        item.setMessage(message);
        item.setError(Boolean.TRUE);
        return item;
    }

    /**
     * 逐表查询并组装一个完整档案。
     */
    private void buildDossier(VehiclePlan plan, VehiclePlanDossierVO result, List<String> warnings) {
        final Object fid = plan.getFid();

        List<VehiclePlanTc> planTc = QuerySupport.safe(VehiclePlanSchema.PLAN_TC, () -> mapper.selectPlanTc(fid, bounds()), warnings, log);
        List<ContainerEntry> containerEntries = QuerySupport.safe(VehiclePlanSchema.CONTAINER_ENTRY, () -> mapper.selectContainerEntries(fid, bounds()), warnings, log);
        List<VehicleEntry> vehicleEntries = QuerySupport.safe(VehiclePlanSchema.VEHICLE_ENTRY, () -> mapper.selectVehicleEntries(fid, bounds()), warnings, log);
        List<Object> entryIds = RowUtils.distinctValues(containerEntries, ContainerEntry::getFentryid);
        // 没有物料信息时直接跳过，避免生成非法的 IN () 条件
        List<Subentryentity> subEntries = entryIds.isEmpty()
                ? Collections.emptyList()
                : QuerySupport.safe(VehiclePlanSchema.SUB_ENTRY, () -> mapper.selectSubEntries(entryIds, bounds()), warnings, log);

        Map<String, List<Subentryentity>> subGroup = RowUtils.groupBy(subEntries, Subentryentity::getFentryid);

        Map<String, TableSectionVO> tables = new LinkedHashMap<>();
        putSection(tables, def(VehiclePlanSchema.PLAN), Collections.singletonList(plan), VehiclePlan.class);
        putSection(tables, def(VehiclePlanSchema.PLAN_TC), planTc, VehiclePlanTc.class);
        putSection(tables, def(VehiclePlanSchema.VEHICLE_ENTRY), vehicleEntries, VehicleEntry.class);
        putSection(tables, def(VehiclePlanSchema.CONTAINER_ENTRY), containerEntries, ContainerEntry.class);
        putSection(tables, def(VehiclePlanSchema.SUB_ENTRY), subEntries, Subentryentity.class);

        List<VehiclePlanEntryVO> entries = new ArrayList<>();
        int boxCount = 0;
        for (ContainerEntry row : containerEntries) {
            String key = RowUtils.keyOf(row.getFentryid());
            List<Subentryentity> boxes = QuerySupport.rowsOf(subGroup, key);
            EntryExtVO ext = new EntryExtVO();
            ext.put(VehiclePlanSchema.SUB_ENTRY, boxes);

            EntryStatsVO stats = new EntryStatsVO();
            stats.setBoxes(boxes.size());

            VehiclePlanEntryVO item = new VehiclePlanEntryVO();
            item.setFentryid(key);
            item.setFseq(row.getFseq());
            item.setRow(row);
            item.setExt(ext);
            item.setStats(stats);

            entries.add(item);
            boxCount += boxes.size();
        }

        VehiclePlanSummaryVO summary = new VehiclePlanSummaryVO();
        summary.setEntryCount(entries.size());
        summary.setBoxCount(boxCount);
        summary.setVehicleCount(vehicleEntries.size());
        summary.setTableCount(tables.size());
        summary.setNonEmptyTableCount(DossierAssembler.countNonEmpty(tables));

        result.setFound(true);
        result.setBillNo(text(plan.getFbillno()));
        result.setFid(RowUtils.keyOf(fid));
        result.setBill(plan);
        result.setTables(tables);
        result.setEntries(entries);
        result.setSummary(summary);
    }

    /**
     * 把 Schema 中的表定义转换为业务 VO。
     */
    private TableDefVO def(String tableName) {
        return VehiclePlanSchema.tableDef(tableName).toVO();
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
