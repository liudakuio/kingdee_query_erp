package com.ruoyi.kingdee.mapper.receivenotice;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.kingdee.domain.PurRecBill;
import com.ruoyi.kingdee.domain.ReceiveNotice;
import com.ruoyi.kingdee.domain.VehiclePlan;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface ReceivenoticeMapper extends BaseMapper<ReceiveNotice> {

    /**
     * 根据单据编号查询采购收货单单号
     */
    List<PurRecBill> selectPurRecBillByFbillno(@Param("fbillno") String fbillno);

    /**
     * 根据单据编号查询采购车辆计划单号
     */
    List<VehiclePlan> selectVehiclePlanByFbillno(@Param("fbillno") String fbillno);
}
