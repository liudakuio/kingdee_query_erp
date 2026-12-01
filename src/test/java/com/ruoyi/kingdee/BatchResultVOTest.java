package com.ruoyi.kingdee;

import com.ruoyi.kingdee.vo.BatchResultVO;
import com.ruoyi.kingdee.vo.PurReceiveDossierVO;
import com.ruoyi.kingdee.vo.PurReceiveSummaryVO;
import com.ruoyi.kingdee.vo.QueryMetaVO;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 统一查询响应工厂测试。
 */
class BatchResultVOTest {

    @Test
    void fromSingleShouldWrapFoundDossier() {
        PurReceiveSummaryVO summary = new PurReceiveSummaryVO();
        summary.setEntryCount(2);
        summary.setBoxCount(4);
        summary.setAttachCount(3);
        summary.setFileCount(5);

        QueryMetaVO meta = new QueryMetaVO();
        meta.setMode("kingdee");

        PurReceiveDossierVO dossier = new PurReceiveDossierVO();
        dossier.setFound(true);
        dossier.setSummary(summary);
        dossier.setMeta(meta);

        BatchResultVO batch = BatchResultVO.fromSingle(dossier);

        assertEquals(1, batch.getTotal());
        assertEquals(1, batch.getFoundCount());
        assertEquals(0, batch.getMissingCount());
        assertEquals("kingdee", batch.getMode());
        assertEquals(1, batch.getItems().size());
        assertSame(dossier, batch.getItems().get(0));
        assertEquals(2L, batch.getTotals().getEntryCount());
        assertEquals(4L, batch.getTotals().getBoxCount());
        assertEquals(3L, batch.getTotals().getAttachCount().longValue());
        assertEquals(5L, batch.getTotals().getFileCount().longValue());
    }

    @Test
    void fromSingleShouldHandleNotFoundAndNull() {
        PurReceiveDossierVO missing = new PurReceiveDossierVO();
        missing.setFound(false);
        BatchResultVO missingBatch = BatchResultVO.fromSingle(missing);
        assertEquals(1, missingBatch.getTotal());
        assertEquals(0, missingBatch.getFoundCount());
        assertEquals(1, missingBatch.getMissingCount());
        assertEquals("demo", missingBatch.getMode());
        assertEquals(1, missingBatch.getItems().size());

        BatchResultVO nullBatch = BatchResultVO.fromSingle(null);
        assertEquals(0, nullBatch.getTotal());
        assertEquals(0, nullBatch.getFoundCount());
        assertEquals(0, nullBatch.getMissingCount());
        assertEquals("demo", nullBatch.getMode());
        assertTrue(nullBatch.getItems().isEmpty());
        assertNotNull(nullBatch.getTotals());
    }
}
