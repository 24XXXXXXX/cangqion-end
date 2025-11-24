package com.sky.service.impl;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alipay.api.AlipayApiException;
import com.alipay.api.AlipayClient;
import com.alipay.api.DefaultAlipayClient;
import com.alipay.api.request.AlipaySystemOauthTokenRequest;
import com.alipay.api.response.AlipaySystemOauthTokenResponse;
import com.sky.constant.MessageConstant;
import com.sky.dto.UserLoginDTO;
import com.sky.entity.User;
import com.sky.exception.LoginFailedException;
import com.sky.mapper.UserMapper;
import com.sky.properties.AlipayProperties;
import com.sky.properties.WeChatProperties;
import com.sky.service.UserService;
import com.sky.utils.HttpClientUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Service
@Slf4j
public class UserServiceImpl implements UserService {

    //微信服务接口地址
    public static final String WX_LOGIN = "https://api.weixin.qq.com/sns/jscode2session";

    @Autowired
    private WeChatProperties weChatProperties;
    @Autowired
    private AlipayProperties alipayProperties;
    @Autowired
    private UserMapper userMapper;

    /**
     * 用户登录（支持微信和支付宝）
     * @param userLoginDTO
     * @return
     */
    public User wxLogin(UserLoginDTO userLoginDTO) {
        String openid;
        Integer loginType = userLoginDTO.getLoginType();
        
        // 判断登录类型：1-微信 2-支付宝
        if (loginType != null && loginType == 2) {
            // 支付宝登录 - 沙箱环境直接使用沙箱买家userId
            log.info("支付宝小程序登录（沙箱环境），authCode: {}", userLoginDTO.getCode());
            // 沙箱买家：vofpjs7865@sandbox.com / 111111
            // 买家userId: 2088722071176584
            openid = "alipay_2088722071176584";
            log.info("使用沙箱买家userId: {}", openid);
        } else {
            // 微信登录（默认）
            log.info("微信小程序登录，code: {}", userLoginDTO.getCode());
            openid = getOpenid(userLoginDTO.getCode());
        }

        //判断openid是否为空，如果为空表示登录失败，抛出业务异常
        if(openid == null){
            throw new LoginFailedException(MessageConstant.LOGIN_FAILED);
        }

        //判断当前用户是否为新用户
        User user = userMapper.getByOpenid(openid);

        //如果是新用户，自动完成注册
        if(user == null){
            user = User.builder()
                    .openid(openid)
                    .createTime(LocalDateTime.now())
                    .build();
            userMapper.insert(user);
        }

        //返回这个用户对象
        return user;
    }

    /**
     * 调用微信接口服务，获取微信用户的openid
     * @param code
     * @return
     */
    private String getOpenid(String code){
        //调用微信接口服务，获得当前微信用户的openid
        Map<String, String> map = new HashMap<>();
        map.put("appid",weChatProperties.getAppid());
        map.put("secret",weChatProperties.getSecret());
        map.put("js_code",code);
        map.put("grant_type","authorization_code");
        String json = HttpClientUtil.doGet(WX_LOGIN, map);

        JSONObject jsonObject = JSON.parseObject(json);
        String openid = jsonObject.getString("openid");
        return openid;
    }

    /**
     * 调用支付宝接口服务，获取支付宝用户的userId
     * @param authCode
     * @return
     */
    private String getAlipayUserId(String authCode) {
        try {
            // 创建支付宝客户端
            AlipayClient alipayClient = new DefaultAlipayClient(
                    alipayProperties.getGatewayUrl(),
                    alipayProperties.getAppId(),
                    alipayProperties.getPrivateKey(),
                    alipayProperties.getFormat(),
                    alipayProperties.getCharset(),
                    alipayProperties.getAlipayPublicKey(),
                    alipayProperties.getSignType()
            );

            // 创建API请求
            AlipaySystemOauthTokenRequest request = new AlipaySystemOauthTokenRequest();
            request.setGrantType("authorization_code");
            request.setCode(authCode);

            // 执行请求
            AlipaySystemOauthTokenResponse response = alipayClient.execute(request);

            if (response.isSuccess()) {
                String userId = response.getUserId();
                log.info("支付宝登录成功，userId: {}", userId);
                return "alipay_" + userId; // 加前缀区分支付宝用户
            } else {
                log.error("支付宝登录失败: {}", response.getSubMsg());
                return null;
            }
        } catch (AlipayApiException e) {
            log.error("支付宝登录异常", e);
            return null;
        }
    }
}
