package cn.nicomoe.aimer.proxy.enums;

import cn.nicomoe.aimer.enums.BaseEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 代理策略编码
 */
@Getter
@RequiredArgsConstructor
public enum ProxyStrategyEnum implements BaseEnum<String> {

    /**
     * proxy-scraper 动态代理
     */
    PROXY_SCRAPER("proxy-scraper", "proxy-scraper 动态代理"),

    /**
     * 站大爷免费代理
     */
    ZDAYE("zdaye", "站大爷免费代理");

    private final String value;

    private final String description;
}
