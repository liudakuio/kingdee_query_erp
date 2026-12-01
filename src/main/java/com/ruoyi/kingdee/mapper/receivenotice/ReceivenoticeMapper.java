package com.ruoyi.kingdee.mapper.receivenotice;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.kingdee.domain.PurRecBill;
import com.ruoyi.kingdee.domain.ReceiveNotice;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface ReceivenoticeMapper extends BaseMapper<ReceiveNotice> {

    /**
     * 根据单据编号查询采购收货单
     */
    List<PurRecBill> selectPurRecBillByFbillno(@Param("fbillno") String fbillno);
}
