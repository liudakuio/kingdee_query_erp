package com.ruoyi.kingdee.controller;

import com.ruoyi.kingdee.service.ExcelTemplateDownloadService;
import com.ruoyi.kingdee.util.ExcelResponseWriter;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * 通用 Excel 模板下载接口，供收货单、物流单、车辆计划等模块复用。
 */
@RestController
@RequestMapping("/kingdee/template")
public class ExcelTemplateController {

    private final ExcelTemplateDownloadService templateDownloadService;

    public ExcelTemplateController(ExcelTemplateDownloadService templateDownloadService) {
        this.templateDownloadService = templateDownloadService;
    }

    /** 按 key 下载模板，例如 key=receiveBoxNo。 */
    @GetMapping("/download")
    public void download(@RequestParam String key, HttpServletResponse response) throws IOException {
        ExcelTemplateDownloadService.TemplateFile file = templateDownloadService.load(key);
        response.setHeader("Cache-Control", "no-store");
        ExcelResponseWriter.write(response, file.getData(), file.getFileName());
    }
}
