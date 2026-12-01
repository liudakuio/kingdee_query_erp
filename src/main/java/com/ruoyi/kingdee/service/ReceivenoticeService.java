package com.ruoyi.kingdee.service;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.ruoyi.kingdee.domain.PurRecBill;
import com.ruoyi.kingdee.mapper.receivenotice.ReceivenoticeMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 收货通知单Service层
 */
@DS("scm")
@Service
public class ReceivenoticeService {

    private static final Logger log = LoggerFactory.getLogger(ReceivenoticeService.class);

    private final ReceivenoticeMapper mapper;

    public ReceivenoticeService(ReceivenoticeMapper mapper) {
        this.mapper = mapper;
    }

    /**
     * 根据收货通知单号查询采购收货单信息
     */
    public List<PurRecBill> selectPurRecBillByFbillno(String fbillno) {
        List<PurRecBill> purRecBills = mapper.selectPurRecBillByFbillno(fbillno);
        return purRecBills;
    }

}
