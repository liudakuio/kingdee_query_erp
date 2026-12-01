package com.ruoyi.kingdee.service;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ruoyi.kingdee.config.KingdeeProperties;
import com.ruoyi.kingdee.constant.ExpressSchema;
import com.ruoyi.kingdee.domain.*;
import com.ruoyi.kingdee.dto.BillQuery;
import com.ruoyi.kingdee.mapper.receivenotice.ReceivenoticeMapper;
import com.ruoyi.kingdee.mapper.vehicleplan.ExpressMapper;
import com.ruoyi.kingdee.mapper.vehicleplan.VehiclePlanMapper;
import com.ruoyi.kingdee.service.support.BatchAssembler;
import com.ruoyi.kingdee.service.support.DossierAssembler;
import com.ruoyi.kingdee.util.BillNos;
import com.ruoyi.kingdee.util.QuerySupport;
import com.ruoyi.kingdee.util.RowUtils;
import com.ruoyi.kingdee.vo.BatchResultVO;
import com.ruoyi.kingdee.vo.BatchTotalsVO;
import com.ruoyi.kingdee.vo.DossierSummaryVO;
import com.ruoyi.kingdee.vo.EntryExtVO;
import com.ruoyi.kingdee.vo.EntryStatsVO;
import com.ruoyi.kingdee.vo.ExpressDossierVO;
import com.ruoyi.kingdee.vo.ExpressEntryVO;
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
import java.util.List;
import java.util.Map;

/**
 * 采购物流单查询：按 fid（主表 → 物料明细 → 箱件信息）逐层查询并组装档案。
 *
 * <p>所有对外返回均为强类型 VO；数据库行仍由 domain 实体承载，
 * 查询失败通过公共工具降级为告警，不把动态 Map 扩散到 Controller。</p>
 */
@DS("de")
@Service
public class ExpressService {

    private static final Logger log = LoggerFactory.getLogger(ExpressService.class);

    private final ExpressMapper expressMapper;
    private final VehiclePlanMapper sharedMapper;
    private final ReceivenoticeMapper receivenoticeMapper;
    private final KingdeeProperties properties;
    private final Environment environment;

    public ExpressService(ExpressMapper expressMapper, VehiclePlanMapper sharedMapper,
                          KingdeeProperties properties, Environment environment,ReceivenoticeMapper receivenoticeMapper) {
        this.expressMapper = expressMapper;
        this.sharedMapper = sharedMapper;
        this.receivenoticeMapper = receivenoticeMapper;
        this.properties = properties;
        this.environment = environment;
    }

    /**
     * 统一查询入口：前端原样传入单号，后端负责拆分与单/批量路由。
     */
    public BatchResultVO queryByCondition(String billNo, String receiveNoticeBillNo) {
        List<String> billNos = resolveNoticeBillNos(receiveNoticeBillNo);
        billNos = BillNos.addBillNos(billNos, billNo);
        if (billNos.isEmpty()) {
            throw new IllegalArgumentException("请输入采购物流单号或者收货通知单号");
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
            throw new IllegalArgumentException("请输入采购物流单号或者收货通知单号");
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
        List<Express> rows = receivenoticeMapper.selectExpressByFbillno(noticeNos);
        for (Express row : rows) {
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
    public ExpressDossierVO query(String billNo) {
        BillQuery query = new BillQuery();
        query.setBillNo(billNo);
        return query(query);
    }

    /**
     * 按单据编号查询整张采购物流单档案。
     */
    public ExpressDossierVO query(BillQuery query) {
        long start = System.currentTimeMillis();
        List<String> warnings = new ArrayList<>();
        ExpressDossierVO result = new ExpressDossierVO();

        String no = QuerySupport.trimToNull(query.getBillNo());
        if (no == null) {
            throw new IllegalArgumentException("请输入采购物流单号");
        }
        BillNos.validate(no);

        List<Express> plans = QuerySupport.safe(ExpressSchema.EXPRESS, () -> expressMapper.selectPage(
                new Page<Express>(1, properties.getMaxCandidates(), false),
                new QueryWrapper<Express>().eq("fbillno", no)).getRecords(), warnings, log);

        if (plans.isEmpty()) {
            result.setMessage("未找到单据编号为 " + no + " 的采购物流单");
        } else {
            if (plans.size() > 1) {
                warnings.add("同一单据编号存在 " + plans.size() + " 条记录，默认展示第一条");
            }
            buildDossier(plans.get(0), result, warnings);
        }
        DossierAssembler.finish(result, start, warnings, environment, ExpressSchema.tableDefs().size());
        return result;
    }

    /**
     * 批量查询：单号以中英文逗号分隔，返回批次汇总对象 + 每个单据的完整档案。
     * 空输入或超过数量上限整体拒绝；单个单号非法 / 查询失败只标记该项。
     */
    public BatchResultVO queryBatch(String billNos) {
        List<String> numbers = BillNos.parse(billNos);
        if (numbers.isEmpty()) {
            throw new IllegalArgumentException("请输入采购物流单号，多个单号用逗号分隔");
        }
        if (numbers.size() > properties.getMaxBatchBills()) {
            throw new IllegalArgumentException("单次最多查询 " + properties.getMaxBatchBills() + " 个单号");
        }

        List<ExpressDossierVO> items = new ArrayList<>();
        for (String no : numbers) {
            ExpressDossierVO item;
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
        for (ExpressDossierVO item : items) {
            if (item.isFound() && item.getSummary() != null) {
                totals.setEntryCount(totals.getEntryCount() + item.getSummary().getEntryCount());
                totals.setBoxCount(totals.getBoxCount() + item.getSummary().getBoxCount());
            }
        }
        return BatchAssembler.build(items, totals, "demo");
    }

    /**
     * 构造单项查询失败结果，保持批量结果结构一致。
     */
    private ExpressDossierVO errorItem(String billNo, String message) {
        ExpressDossierVO item = new ExpressDossierVO();
        item.setBillNo(billNo);
        item.setMessage(message);
        item.setError(Boolean.TRUE);
        return item;
    }

    /**
     * 逐表查询并组装一个完整档案。
     */
    private void buildDossier(Express plan, ExpressDossierVO result, List<String> warnings) {
        final Object fid = plan.getFid();

        List<ExpressTc> planTc = QuerySupport.safe(ExpressSchema.EXPRESS_TC, () -> expressMapper.selectExpressTc(fid, bounds()), warnings, log);
        List<ContainerEntry> containerEntries = QuerySupport.safe(ExpressSchema.CONTAINER_ENTRY, () -> sharedMapper.selectContainerEntries(fid, bounds()), warnings, log);
        List<Object> entryIds = RowUtils.distinctValues(containerEntries, ContainerEntry::getFentryid);
        // 没有物料明细时跳过箱件查询，避免生成非法的 IN () 条件
        List<Subentryentity> subEntries = entryIds.isEmpty()
                ? Collections.emptyList()
                : QuerySupport.safe(ExpressSchema.SUB_ENTRY, () -> sharedMapper.selectSubEntries(entryIds, bounds()), warnings, log);

        Map<String, List<Subentryentity>> subGroup = RowUtils.groupBy(subEntries, Subentryentity::getFentryid);

        Map<String, TableSectionVO> tables = new LinkedHashMap<>();
        putSection(tables, def(ExpressSchema.EXPRESS), Collections.singletonList(plan), Express.class);
        putSection(tables, def(ExpressSchema.EXPRESS_TC), planTc, ExpressTc.class);
        putSection(tables, def(ExpressSchema.CONTAINER_ENTRY), containerEntries, ContainerEntry.class);
        putSection(tables, def(ExpressSchema.SUB_ENTRY), subEntries, Subentryentity.class);

        List<ExpressEntryVO> entries = new ArrayList<>();
        int boxCount = 0;
        for (ContainerEntry row : containerEntries) {
            String key = RowUtils.keyOf(row.getFentryid());
            List<Subentryentity> boxes = QuerySupport.rowsOf(subGroup, key);
            EntryExtVO ext = new EntryExtVO();
            ext.put(ExpressSchema.SUB_ENTRY, boxes);

            EntryStatsVO stats = new EntryStatsVO();
            stats.setBoxes(boxes.size());

            ExpressEntryVO item = new ExpressEntryVO();
            item.setFentryid(key);
            item.setFseq(row.getFseq());
            item.setRow(row);
            item.setExt(ext);
            item.setStats(stats);

            entries.add(item);
            boxCount += boxes.size();
        }

        DossierSummaryVO summary = new DossierSummaryVO();
        summary.setEntryCount(entries.size());
        summary.setBoxCount(boxCount);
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
        return ExpressSchema.tableDef(tableName).toVO();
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
