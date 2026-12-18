package cn.nicomoe.aimer.proxy.strategy.impl;

import cn.nicomoe.aimer.proxy.enums.ProxyStrategyEnum;
import cn.nicomoe.aimer.proxy.enums.ProxyTypeEnum;
import cn.nicomoe.aimer.proxy.strategy.ProxyStrategy;
import com.dtflys.forest.http.ForestProxy;
import org.springframework.stereotype.Component;

/**
 * 站大爷免费代理策略。
 */
@Component
public class ZdayeProxyStrategy implements ProxyStrategy {

    @Override
    public ProxyStrategyEnum getCode() {
        return ProxyStrategyEnum.ZDAYE;
    }

    @Override
    public ForestProxy acquire(ProxyTypeEnum type) {
        return null;
    }
}
