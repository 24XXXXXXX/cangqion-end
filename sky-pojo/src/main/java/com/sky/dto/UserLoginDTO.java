package com.sky.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * C端用户登录
 */
@Data
public class UserLoginDTO implements Serializable {

    private String code; // 微信登录code 或 支付宝authCode
    private Integer loginType; // 登录类型：1-微信 2-支付宝

}
