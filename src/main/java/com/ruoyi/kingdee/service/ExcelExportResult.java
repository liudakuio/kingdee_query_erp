package com.ruoyi.kingdee.service;

/**
 * 导出结果：文件字节与用于文件名的主题。
 */
public final class ExcelExportResult {

    private final byte[] data;
    private final String subject;

    public ExcelExportResult(byte[] data, String subject) {
        this.data = data;
        this.subject = subject;
    }

    public byte[] getData() {
        return data;
    }

    public String getSubject() {
        return subject;
    }
}
