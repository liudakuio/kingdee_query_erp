package com.ruoyi.kingdee.controller;

import com.ruoyi.kingdee.common.AjaxResult;
import com.ruoyi.kingdee.dto.BatchBillQuery;
import com.ruoyi.kingdee.dto.BillQuery;
import com.ruoyi.kingdee.service.VehiclePlanExcelService;
import com.ruoyi.kingdee.service.VehiclePlanService;
import com.ruoyi.kingdee.util.BillNos;
import com.ruoyi.kingdee.util.ExcelResponseWriter;
import com.ruoyi.kingdee.vo.BatchResultVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * 采购车辆计划查询接口。响应体与若依前端 request.js 约定一致：{code, msg, data}。
 */
@RestController
@RequestMapping("/kingdee/vehicleplan")
public class VehiclePlanController {

    private final VehiclePlanService service;
    private final VehiclePlanExcelService excelExportService;

    public VehiclePlanController(VehiclePlanService service, VehiclePlanExcelService excelExportService) {
        this.service = service;
        this.excelExportService = excelExportService;
    }

    /** 主查询：单号/内码查单档案；billNos 或逗号分隔的 billNo 查批量结果。 */
    @GetMapping("/query")
    public AjaxResult query(@ModelAttribute BillQuery query) {
        String batchNos = query.batchNos();
        if (batchNos != null) {
            return AjaxResult.success(service.queryBatch(batchNos));
        }
        return AjaxResult.success(BatchResultVO.fromSingle(service.query(query)));
    }

    /** 导出 Excel：table 留空或 all 时导出全部 5 张表，每张一个工作表。 */
    @GetMapping("/export")
    public void export(@ModelAttribute BillQuery query, HttpServletResponse response) throws IOException {
        byte[] data = excelExportService.build(query.getBillNo(), query.getFid(), query.getTable());
        String subject = query.getBillNo() != null && !query.getBillNo().trim().isEmpty()
                ? query.getBillNo().trim()
                : (query.getFid() != null && !query.getFid().trim().isEmpty() ? query.getFid().trim() : "query");
        ExcelResponseWriter.write(response, data,
                "采购车辆计划_" + subject + "_" + ExcelResponseWriter.scopeOf(
                        query.getTable(), VehiclePlanExcelService.ALL_TABLES) + ".xlsx");
    }

    /** 批量导出 Excel：多个单据的数据追加到同一张表，末尾标注来源单据编号。 */
    @GetMapping("/exportBatch")
    public void exportBatch(@ModelAttribute BatchBillQuery query, HttpServletResponse response) throws IOException {
        byte[] data = excelExportService.buildBatch(query.getBillNos(), query.getTable());
        ExcelResponseWriter.write(response, data,
                "采购车辆计划_批量" + BillNos.parse(query.getBillNos()).size() + "单_" + ExcelResponseWriter.scopeOf(
                        query.getTable(), VehiclePlanExcelService.ALL_TABLES) + ".xlsx");
    }
}
