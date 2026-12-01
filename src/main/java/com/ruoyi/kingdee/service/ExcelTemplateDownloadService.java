package com.ruoyi.kingdee.service;

import com.ruoyi.kingdee.constant.ExcelTemplate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.util.FileCopyUtils;

import java.io.IOException;

/**
 * Excel 模板下载服务：按模板 key 从 classpath 读取资源字节。
 */
@Service
public class ExcelTemplateDownloadService {

    private static final Logger log = LoggerFactory.getLogger(ExcelTemplateDownloadService.class);

    /**
     * @param key 模板 key，见 {@link ExcelTemplate}
     * @return 模板字节与浏览器下载文件名
     */
    public TemplateFile load(String key) {
        ExcelTemplate template = ExcelTemplate.fromKey(key);
        ClassPathResource resource = new ClassPathResource(template.getResourcePath());
        if (!resource.exists()) {
            log.error("模板文件不存在，key={}, path={}", key, template.getResourcePath());
            throw new IllegalArgumentException("模板文件不存在：" + template.getDownloadFileName());
        }
        try {
            return new TemplateFile(FileCopyUtils.copyToByteArray(resource.getInputStream()),
                    template.getDownloadFileName());
        } catch (IOException e) {
            log.error("读取模板失败，key={}, path={}", key, template.getResourcePath(), e);
            throw new IllegalStateException("读取模板失败：" + template.getDownloadFileName(), e);
        }
    }

    /**
     * 模板下载内容。
     */
    public static final class TemplateFile {
        private final byte[] data;
        private final String fileName;

        TemplateFile(byte[] data, String fileName) {
            this.data = data;
            this.fileName = fileName;
        }

        public byte[] getData() {
            return data;
        }

        public String getFileName() {
            return fileName;
        }
    }
}
