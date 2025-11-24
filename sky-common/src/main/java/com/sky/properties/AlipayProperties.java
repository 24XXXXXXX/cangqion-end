package com.sky.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 支付宝沙箱配置属性
 */
@Component
@ConfigurationProperties(prefix = "sky.alipay")
@Data
public class AlipayProperties {

    private String appId; // 应用ID
    private String privateKey; // 应用私钥
    private String alipayPublicKey; // 支付宝公钥
    private String gatewayUrl; // 支付宝网关地址（沙箱环境）
    private String notifyUrl; // 支付成功回调地址
    private String returnUrl; // 支付成功跳转地址
    private String signType; // 签名方式，默认RSA2
    private String charset; // 字符编码，默认UTF-8
    private String format; // 数据格式，默认json

}

