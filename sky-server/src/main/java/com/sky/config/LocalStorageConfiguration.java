package com.sky.config;

import com.sky.properties.LocalStorageProperties;
import com.sky.utils.LocalFileStorageUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 本地文件存储配置类
 */
@Configuration
@Slf4j
public class LocalStorageConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public LocalFileStorageUtil localFileStorageUtil(LocalStorageProperties localStorageProperties){
        log.info("开始创建本地文件存储工具类对象：{}", localStorageProperties);
        return new LocalFileStorageUtil(
                localStorageProperties.getUploadPath(),
                localStorageProperties.getAccessUrl()
        );
    }
}

