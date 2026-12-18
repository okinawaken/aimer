package cn.nicomoe.aimer.proxy.enums;

import cn.nicomoe.aimer.enums.BaseEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 代理协议类型
 */
@Getter
@RequiredArgsConstructor
public enum ProxyTypeEnum implements BaseEnum<String> {

    /**
     * HTTP 代理
     */
    HTTP("http", "HTTP 代理"),

    /**
     * SOCKS4 代理
     */
    SOCKS4("socks4", "SOCKS4 代理"),

    /**
     * SOCKS5 代理
     */
    SOCKS5("socks5", "SOCKS5 代理");

    private final String value;

    private final String description;
}
