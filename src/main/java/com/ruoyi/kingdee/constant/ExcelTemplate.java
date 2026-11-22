package com.ruoyi.kingdee.constant;

/**
 * 可下载的 Excel 模板注册表。
 *
 * <p>新增模板时只需：把 xlsx 放入 classpath 的 template 目录，并在此追加一个枚举值。
 * key 由前端传入，走白名单校验，避免任意 classpath 文件读取。</p>
 */
public enum ExcelTemplate {

    /** 采购收货单：修改收货通知单箱号信息模板。 */
    RECEIVE_BOX_NO("receiveBoxNo", "template/receive-box-no-template.xlsx", "修改收货通知单箱号信息模板.xlsx");

    private final String key;
    private final String resourcePath;
    private final String downloadFileName;

    ExcelTemplate(String key, String resourcePath, String downloadFileName) {
        this.key = key;
        this.resourcePath = resourcePath;
        this.downloadFileName = downloadFileName;
    }

    public String getKey() {
        return key;
    }

    public String getResourcePath() {
        return resourcePath;
    }

    public String getDownloadFileName() {
        return downloadFileName;
    }

    /** 按 key 精确匹配；未知 key 返回 400 提示。 */
    public static ExcelTemplate fromKey(String key) {
        if (key == null || key.trim().isEmpty()) {
            throw new IllegalArgumentException("缺少模板类型 key");
        }
        for (ExcelTemplate template : values()) {
            if (template.key.equalsIgnoreCase(key.trim())) {
                return template;
            }
        }
        throw new IllegalArgumentException("未知模板类型：" + key);
    }
}
