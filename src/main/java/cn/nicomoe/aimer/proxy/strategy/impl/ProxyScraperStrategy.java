package cn.nicomoe.aimer.proxy.strategy.impl;

import cn.nicomoe.aimer.proxy.enums.ProxyStrategyEnum;
import cn.nicomoe.aimer.proxy.enums.ProxyTypeEnum;
import cn.nicomoe.aimer.proxy.strategy.ProxyStrategy;
import com.dtflys.forest.http.ForestProxy;
import org.springframework.stereotype.Component;

/**
 * proxy-scraper 动态代理策略：拉取 HTTP 代理列表并轮换使用。
 */
@Component
public class ProxyScraperStrategy implements ProxyStrategy {

    @Override
    public ProxyStrategyEnum getCode() {
        return ProxyStrategyEnum.PROXY_SCRAPER;
    }

    @Override
    public ForestProxy acquire(ProxyTypeEnum type) {
        return null;
    }
}
