package com.ruoyi.kingdee.controller;

import com.ruoyi.kingdee.service.ReceivenoticeService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/kingdee/receivenotice")
public class ReceiptnoticeController {

    private final ReceivenoticeService service;

    public ReceiptnoticeController(ReceivenoticeService service) {
        this.service = service;
    }
}
