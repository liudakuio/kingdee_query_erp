package com.ruoyi.kingdee.dto;

import com.ruoyi.kingdee.util.BillNos;
import lombok.Data;

/**
 * 单档案查询条件。
 *
 * <p>前端只传原始单号，后端负责解析单号列表、单查与批量路由。</p>
 */
@Data
public class BillQuery {

    /** 单据编号，可包含中英文逗号分隔的多个单号。 */
    private String billNo;

    /** 收货通知单号，可包含中英文逗号分隔的多个单号。 */
    private String receiveNoticeBillNo;

    /** 指定导出的表名，留空或 all 表示全部表。 */
    private String table;

    /** 逗号分隔的单号列表；有值时走批量查询。 */
    private String billNos;

    /** 解析批量单号：优先 billNos，其次兼容 billNo 中的逗号。 */
    public String batchNos() {
        if (billNos != null && !billNos.trim().isEmpty()) {
            return billNos;
        }
        return BillNos.isMultiple(billNo) ? billNo : null;
    }
}
