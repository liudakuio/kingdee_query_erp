package com.ruoyi.kingdee;

import com.ruoyi.kingdee.common.GlobalExceptionHandler;
import com.ruoyi.kingdee.controller.ExcelTemplateController;
import com.ruoyi.kingdee.service.ExcelTemplateDownloadService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 通用模板下载接口测试：合法 key 返回 xlsx 附件，未知 key 返回协议错误。
 */
class ExcelTemplateControllerTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new ExcelTemplateController(new ExcelTemplateDownloadService()))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void shouldDownloadReceiveBoxNoTemplate() throws Exception {
        MvcResult result = mockMvc.perform(get("/kingdee/template/download").param("key", "receiveBoxNo"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(header().string("Content-Disposition", containsString("filename*=UTF-8''")))
                .andReturn();

        byte[] data = result.getResponse().getContentAsByteArray();
        assertTrue(data.length > 0);
        assertEquals('P', data[0]);
        assertEquals('K', data[1]);
    }

    @Test
    void shouldRejectUnknownTemplateKey() throws Exception {
        mockMvc.perform(get("/kingdee/template/download").param("key", "unknown"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.msg").value(containsString("未知模板类型")));
    }
}
