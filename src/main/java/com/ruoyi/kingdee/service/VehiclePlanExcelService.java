package com.ruoyi.kingdee.service;

import com.ruoyi.kingdee.constant.VehiclePlanSchema;
import com.ruoyi.kingdee.dto.BillQuery;
import com.ruoyi.kingdee.service.export.TableExportCustomizer;
import com.ruoyi.kingdee.vo.BatchResultVO;
import com.ruoyi.kingdee.vo.DossierResultVO;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 采购车辆计划导出：复用通用导出逻辑，本类只提供查询入口、表名与字段标签。
 */
@Service
public class VehiclePlanExcelService extends AbstractTableExportService {

    /**
     * 导出全部表。
     */
    public static final String ALL_TABLES = AbstractTableExportService.ALL_TABLES;

    private final VehiclePlanService queryService;

    public VehiclePlanExcelService(VehiclePlanService queryService,
                                   ObjectProvider<TableExportCustomizer> customizers) {
        super(customizers);
        this.queryService = queryService;
    }

    /**
     * 统一导出入口：查询条件解析与单/批量格式选择都在服务层完成。
     */
    public ExcelExportResult export(BillQuery query) throws IOException {
        return exportByBillNos(queryService.resolveBillNos(query), query.getTable());
    }

    @Override
    protected DossierResultVO queryDossier(String billNo, String fid) {
        return queryService.query(billNo);
    }

    @Override
    protected BatchResultVO queryBatchDossier(String billNos) {
        return queryService.queryBatch(billNos);
    }

    @Override
    protected List<String> tableNames() {
        List<String> names = new ArrayList<>();
        for (VehiclePlanSchema.TableDef def : VehiclePlanSchema.tableDefs()) {
            names.add(def.getName());
        }
        return names;
    }

    @Override
    protected Map<String, String> columnLabels() {
        return VehiclePlanSchema.columnLabels();
    }
}
