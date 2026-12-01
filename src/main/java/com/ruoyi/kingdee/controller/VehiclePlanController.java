package com.ruoyi.kingdee.controller;

import com.ruoyi.kingdee.common.AjaxResult;
import com.ruoyi.kingdee.dto.BillQuery;
import com.ruoyi.kingdee.service.ExcelExportResult;
import com.ruoyi.kingdee.service.VehiclePlanExcelService;
import com.ruoyi.kingdee.service.VehiclePlanService;
import com.ruoyi.kingdee.util.ExcelResponseWriter;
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

    /** 主查询：前端原样传入单号，后端统一拆分并路由单查或批量。 */
    @GetMapping("/query")
    public AjaxResult query(@ModelAttribute BillQuery query) {
        return AjaxResult.success(service.queryByCondition(query));
    }

    /** 导出 Excel：table 留空或 all 时导出全部 5 张表，每张一个工作表。 */
    @GetMapping("/export")
    public void export(@ModelAttribute BillQuery query, HttpServletResponse response) throws IOException {
        ExcelExportResult result = excelExportService.export(query);
        ExcelResponseWriter.write(response, result.getData(),
                "采购车辆计划_" + result.getSubject() + "_" + ExcelResponseWriter.scopeOf(
                        query.getTable(), VehiclePlanExcelService.ALL_TABLES) + ".xlsx");
    }

}
