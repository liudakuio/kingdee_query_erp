package com.ruoyi.kingdee.mapper.receivenotice;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.kingdee.domain.Express;
import com.ruoyi.kingdee.domain.PurRecBill;
import com.ruoyi.kingdee.domain.ReceiveNotice;
import com.ruoyi.kingdee.domain.VehiclePlan;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface ReceivenoticeMapper extends BaseMapper<ReceiveNotice> {

    /**
     * 根据多个收货通知单号查询采购收货单单号
     */
    List<PurRecBill> selectPurRecBillByFbillno(@Param("fbillnos") List<String> fbillnos);

    /**
     * 根据多个收货通知单号查询采购车辆计划单号
     */
    List<VehiclePlan> selectVehiclePlanByFbillno(@Param("fbillnos") List<String> fbillnos);

    /**
     * 根据多个收货通知单号查询采购物流单单号
     */
    List<Express> selectExpressByFbillno(@Param("fbillnos") List<String> fbillnos);
}
