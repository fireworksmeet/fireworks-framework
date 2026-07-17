package com.yzm.fireworks.webmvc.enums;

import com.fasterxml.jackson.annotation.JsonValue;
import com.yzm.fireworks.api.enums.CodeEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 客户端类型：描述"用什么形态访问"，与分发渠道 / 操作系统平台无关。
 *
 * @author JYuan
 */
@Getter
@AllArgsConstructor
public enum ClientType implements CodeEnum<Integer> {

    WEB(10, "Web"),
    APP(20, "App"),
    MINI(30, "小程序"),
    PC(40, "PC 客户端"),
    UNKNOWN(90, "未知"),
    ;

    @JsonValue
    private final Integer code;
    private final String label;
}
