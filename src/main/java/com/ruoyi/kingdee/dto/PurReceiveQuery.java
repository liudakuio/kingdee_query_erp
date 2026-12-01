package com.ruoyi.kingdee.dto;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 采购收货单查询条件。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class PurReceiveQuery extends BillQuery {

    private String receiveNoticeBillNo;
}
