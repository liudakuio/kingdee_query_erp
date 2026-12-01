package com.ruoyi.kingdee;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 接口 JSON 契约兼容性测试。
 *
 * <p>重构后 VO 的字段名、字段顺序和可选字段缺失行为必须与旧 Map 响应保持一致，
 * 避免影响现有 ruoyi-ui 页面。</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
class ApiContractCompatibilityTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void foundDossierShouldKeepBusinessFieldNames() throws Exception {
        mockMvc.perform(get("/kingdee/receive/query").param("billNo", "CGSH-20261111-0001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.foundCount").value(1))
                .andExpect(jsonPath("$.data.items.length()").value(1))
                .andExpect(jsonPath("$.data.items[0].found").value(true))
                .andExpect(jsonPath("$.data.items[0].ambiguous").value(false))
                .andExpect(jsonPath("$.data.items[0].candidates").isArray())
                .andExpect(jsonPath("$.data.items[0].billNo").value("CGSH-20261111-0001"))
                .andExpect(jsonPath("$.data.items[0].fid").value("1001"))
                .andExpect(jsonPath("$.data.items[0].bill").exists())
                .andExpect(jsonPath("$.data.items[0].tables").exists())
                .andExpect(jsonPath("$.data.items[0].entries").isArray())
                .andExpect(jsonPath("$.data.items[0].summary.entryCount").value(2))
                .andExpect(jsonPath("$.data.items[0].warnings").isArray())
                .andExpect(jsonPath("$.data.items[0].meta.queriedAt").exists())
                .andExpect(jsonPath("$.data.items[0].meta.elapsedMs").exists())
                .andExpect(jsonPath("$.data.items[0].meta.mode").value("demo"))
                .andExpect(jsonPath("$.data.items[0].meta.tableCount").value(13))
                .andExpect(jsonPath("$.data.items[0].message").doesNotExist())
                .andExpect(jsonPath("$.data.items[0].error").doesNotExist());
    }

    @Test
    void fuzzyQueryShouldOmitFullDossierFields() throws Exception {
        mockMvc.perform(get("/kingdee/receive/query")
                        .param("billNo", "CGSH-20261111-000").param("fuzzy", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.foundCount").value(0))
                .andExpect(jsonPath("$.data.items[0].found").value(false))
                .andExpect(jsonPath("$.data.items[0].candidates.length()").value(2))
                .andExpect(jsonPath("$.data.items[0].message").exists())
                .andExpect(jsonPath("$.data.items[0].billNo").doesNotExist())
                .andExpect(jsonPath("$.data.items[0].bill").doesNotExist())
                .andExpect(jsonPath("$.data.items[0].tables").doesNotExist())
                .andExpect(jsonPath("$.data.items[0].entries").doesNotExist())
                .andExpect(jsonPath("$.data.items[0].summary").doesNotExist());
    }

    @Test
    void batchItemShouldKeepErrorFieldOnlyOnFailure() throws Exception {
        mockMvc.perform(get("/kingdee/receive/query").param("billNos", "CGSH-20261111-0001,A'B"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(2))
                .andExpect(jsonPath("$.data.foundCount").value(1))
                .andExpect(jsonPath("$.data.missingCount").value(1))
                .andExpect(jsonPath("$.data.totals.entryCount").value(2))
                .andExpect(jsonPath("$.data.totals.attachCount").value(3))
                .andExpect(jsonPath("$.data.mode").value("demo"))
                .andExpect(jsonPath("$.data.items[0].error").doesNotExist())
                .andExpect(jsonPath("$.data.items[1].error").value(true))
                .andExpect(jsonPath("$.data.items[1].billNo").value("A'B"));
    }
}
