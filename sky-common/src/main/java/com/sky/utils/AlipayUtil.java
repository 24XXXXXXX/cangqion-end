package com.sky.utils;

import com.alibaba.fastjson.JSONObject;
import com.alipay.api.AlipayApiException;
import com.alipay.api.AlipayClient;
import com.alipay.api.DefaultAlipayClient;
import com.alipay.api.request.AlipayTradePagePayRequest;
import com.alipay.api.request.AlipayTradeWapPayRequest;
import com.alipay.api.request.AlipayTradeRefundRequest;
import com.alipay.api.request.AlipayTradeCreateRequest;
import com.alipay.api.response.AlipayTradeCreateResponse;
import com.sky.properties.AlipayProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * 支付宝支付工具类
 */
@Component
@Slf4j
public class AlipayUtil {

    @Autowired
    private AlipayProperties alipayProperties;

    /**
     * 获取支付宝客户端
     */
    private AlipayClient getAlipayClient() {
        return new DefaultAlipayClient(
                alipayProperties.getGatewayUrl(),
                alipayProperties.getAppId(),
                alipayProperties.getPrivateKey(),
                alipayProperties.getFormat(),
                alipayProperties.getCharset(),
                alipayProperties.getAlipayPublicKey(),
                alipayProperties.getSignType()
        );
    }

    /**
     * 手机网站支付（适用于小程序）
     *
     * @param outTradeNo 商户订单号
     * @param totalAmount 订单总金额
     * @param subject 订单标题
     * @return 支付表单HTML
     */
    public String wapPay(String outTradeNo, BigDecimal totalAmount, String subject) {
        AlipayClient alipayClient = getAlipayClient();
        AlipayTradeWapPayRequest request = new AlipayTradeWapPayRequest();
        
        // 设置回调地址
        request.setNotifyUrl(alipayProperties.getNotifyUrl());
        request.setReturnUrl(alipayProperties.getReturnUrl());

        // 设置请求参数
        JSONObject bizContent = new JSONObject();
        bizContent.put("out_trade_no", outTradeNo);
        bizContent.put("total_amount", totalAmount.toString());
        bizContent.put("subject", subject);
        bizContent.put("product_code", "QUICK_WAP_WAY");
        
        request.setBizContent(bizContent.toString());
        
        try {
            // 调用SDK生成表单
            String result = alipayClient.pageExecute(request).getBody();
            log.info("支付宝支付表单生成成功：{}", result);
            return result;
        } catch (AlipayApiException e) {
            log.error("支付宝支付调用失败", e);
            throw new RuntimeException("支付宝支付调用失败", e);
        }
    }

    /**
     * 电脑网站支付
     *
     * @param outTradeNo 商户订单号
     * @param totalAmount 订单总金额
     * @param subject 订单标题
     * @return 支付表单HTML
     */
    public String pagePay(String outTradeNo, BigDecimal totalAmount, String subject) {
        AlipayClient alipayClient = getAlipayClient();
        AlipayTradePagePayRequest request = new AlipayTradePagePayRequest();
        
        // 设置回调地址
        request.setNotifyUrl(alipayProperties.getNotifyUrl());
        request.setReturnUrl(alipayProperties.getReturnUrl());

        // 设置请求参数
        JSONObject bizContent = new JSONObject();
        bizContent.put("out_trade_no", outTradeNo);
        bizContent.put("total_amount", totalAmount.toString());
        bizContent.put("subject", subject);
        bizContent.put("product_code", "FAST_INSTANT_TRADE_PAY");
        
        request.setBizContent(bizContent.toString());
        
        try {
            // 调用SDK生成表单
            String result = alipayClient.pageExecute(request).getBody();
            log.info("支付宝支付表单生成成功：{}", result);
            return result;
        } catch (AlipayApiException e) {
            log.error("支付宝支付调用失败", e);
            throw new RuntimeException("支付宝支付调用失败", e);
        }
    }

    /**
     * 统一收单交易创建接口（适用于小程序）
     *
     * @param outTradeNo 商户订单号
     * @param totalAmount 订单总金额
     * @param subject 订单标题
     * @param buyerId 买家支付宝用户ID（可选，小程序可不传）
     * @return 支付宝交易号 trade_no
     */
    public String createTrade(String outTradeNo, BigDecimal totalAmount, String subject, String buyerId) {
        log.info("========== AlipayUtil.createTrade 开始 ==========");
        
        AlipayClient alipayClient = getAlipayClient();
        AlipayTradeCreateRequest request = new AlipayTradeCreateRequest();
        
        // 设置回调地址
        request.setNotifyUrl(alipayProperties.getNotifyUrl());
        log.info("回调地址: {}", alipayProperties.getNotifyUrl());

        // 设置请求参数
        JSONObject bizContent = new JSONObject();
        bizContent.put("out_trade_no", outTradeNo);
        bizContent.put("total_amount", totalAmount.toString());
        bizContent.put("subject", subject);
        
        // 沙箱环境使用 QUICK_MSECURITY_PAY 产品码（更通用）
        // JSAPI_PAY 在沙箱环境可能不支持
        bizContent.put("product_code", "QUICK_MSECURITY_PAY");
        log.info("使用产品码: QUICK_MSECURITY_PAY");
        
        // 添加买家信息（必填）
        if (buyerId != null && !buyerId.isEmpty()) {
            bizContent.put("buyer_id", buyerId);
            log.info("设置买家ID: {}", buyerId);
        } else {
            log.warn("⚠️ 警告：未设置买家ID（buyer_id为空），可能导致支付失败");
        }
        
        request.setBizContent(bizContent.toString());
        log.info("请求参数(bizContent): {}", bizContent.toString());
        log.info("网关地址: {}", alipayProperties.getGatewayUrl());
        log.info("APPID: {}", alipayProperties.getAppId());
        
        try {
            log.info("开始调用支付宝接口...");
            AlipayTradeCreateResponse response = alipayClient.execute(request);
            
            log.info("支付宝接口响应: code={}, msg={}, subCode={}, subMsg={}", 
                response.getCode(), response.getMsg(), response.getSubCode(), response.getSubMsg());
            log.info("完整响应体: {}", response.getBody());
            
            if (response.isSuccess()) {
                String tradeNo = response.getTradeNo();
                log.info("✅ 支付宝订单创建成功！");
                log.info("交易号(trade_no): {}", tradeNo);
                log.info("========== AlipayUtil.createTrade 结束 ==========");
                return tradeNo;
            } else {
                log.error("❌ 支付宝订单创建失败");
                log.error("错误码: {}", response.getSubCode());
                log.error("错误信息: {}", response.getSubMsg());
                log.error("========== AlipayUtil.createTrade 结束 ==========");
                throw new RuntimeException("支付宝订单创建失败: " + response.getSubMsg());
            }
        } catch (AlipayApiException e) {
            log.error("❌ 支付宝订单创建异常");
            log.error("异常类型: {}", e.getClass().getName());
            log.error("异常信息: {}", e.getMessage());
            log.error("错误码: {}", e.getErrCode());
            log.error("错误描述: {}", e.getErrMsg());
            log.error("========== AlipayUtil.createTrade 结束 ==========");
            throw new RuntimeException("支付宝订单创建异常", e);
        }
    }

    /**
     * 退款
     *
     * @param outTradeNo 商户订单号
     * @param refundAmount 退款金额
     * @param refundReason 退款原因
     * @return 退款结果
     */
    public String refund(String outTradeNo, BigDecimal refundAmount, String refundReason) {
        AlipayClient alipayClient = getAlipayClient();
        AlipayTradeRefundRequest request = new AlipayTradeRefundRequest();

        // 设置请求参数
        JSONObject bizContent = new JSONObject();
        bizContent.put("out_trade_no", outTradeNo);
        bizContent.put("refund_amount", refundAmount.toString());
        bizContent.put("refund_reason", refundReason);
        
        request.setBizContent(bizContent.toString());
        
        try {
            String result = alipayClient.execute(request).getBody();
            log.info("支付宝退款成功：{}", result);
            return result;
        } catch (AlipayApiException e) {
            log.error("支付宝退款失败", e);
            throw new RuntimeException("支付宝退款失败", e);
        }
    }
}

