package com.sky.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 本地文件存储配置属性
 */
@Component
@ConfigurationProperties(prefix = "sky.localstorage")
@Data
public class LocalStorageProperties {

    private String uploadPath; // 文件上传路径（本地磁盘路径）
    private String accessUrl;  // 文件访问URL前缀

}

