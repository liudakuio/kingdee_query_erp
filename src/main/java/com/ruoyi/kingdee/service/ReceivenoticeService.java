package com.ruoyi.kingdee.service;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.ruoyi.kingdee.mapper.receivenotice.ReceivenoticeMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@DS("scm")
@Service
public class ReceivenoticeService {

    private static final Logger log = LoggerFactory.getLogger(ReceivenoticeService.class);

    private final ReceivenoticeMapper mapper;

    public ReceivenoticeService(ReceivenoticeMapper mapper) {
        this.mapper = mapper;
    }

}
