package com.ruoyi.kingdee.util;

import java.util.*;

/**
 * 多单号解析：兼容中英文逗号，去除空白与空项、去重并保持输入顺序。
 * 只负责拆分，单号合法性与数量上限由 PurReceiveService 统一校验。
 */
public final class BillNos {

    private BillNos() {
    }

    public static List<String> parse(String value) {
        Set<String> numbers = new LinkedHashSet<>();
        if (value == null || value.trim().isEmpty()) {
            return new ArrayList<>(numbers);
        }
        for (String part : value.split("[,，]")) {
            String no = part.trim();
            if (!no.isEmpty()) {
                numbers.add(no);
            }
        }
        return new ArrayList<>(numbers);
    }

    /**
     * 输入框是否包含多个单号，供前端/后端选择批量通道。
     */
    public static boolean isMultiple(String value) {
        return value != null && (value.indexOf(',') >= 0 || value.indexOf('，') >= 0);
    }

    /**
     * 单号白名单校验：长度不超过 64，仅允许字母、数字、汉字及 . _ - / ，
     * 杜绝引号、空格、通配符等注入字符。收货单与车辆计划共用此规则。
     */
    public static void validate(String value) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException("单据编号不能为空");
        }
        if (value.length() > 64) {
            throw new IllegalArgumentException("单据编号长度不能超过 64 个字符");
        }
        for (char c : value.toCharArray()) {
            if (!Character.isLetterOrDigit(c) && c != '.' && c != '_' && c != '-' && c != '/') {
                throw new IllegalArgumentException("单据编号包含非法字符：" + c);
            }
        }
    }

    /**
     * 合并单号列表：兼容中英文逗号、空白与空值，去重并保持原有顺序。
     */
    public static List<String> addBillNos(List<String> billNos, String billNo) {
        LinkedHashSet<String> result = new LinkedHashSet<>();
        if (billNos != null) {
            result.addAll(billNos);
        }
        result.addAll(parse(billNo));
        return new ArrayList<String>(result);
    }
}
