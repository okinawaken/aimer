package cn.nicomoe.aimer.proxy.service.impl;

import cn.nicomoe.aimer.proxy.enums.ProxyStrategyEnum;
import cn.nicomoe.aimer.proxy.enums.ProxyTypeEnum;
import cn.nicomoe.aimer.proxy.service.ProxyProviderService;
import cn.nicomoe.aimer.proxy.strategy.ProxyStrategy;
import com.dtflys.forest.http.ForestProxy;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Service;
import xyz.erupt.core.exception.EruptWebApiRuntimeException;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * 代理提供者实现
 */
@Service
@RequiredArgsConstructor
public class ProxyProviderServiceImpl implements ProxyProviderService {

    private final ApplicationContext applicationContext;

    private final Map<ProxyStrategyEnum, ProxyStrategy> strategyMap = new HashMap<>();

    @PostConstruct
    public void init() {
        Map<String, ProxyStrategy> beansOfType = applicationContext.getBeansOfType(ProxyStrategy.class);
        for (ProxyStrategy proxyStrategy : beansOfType.values()) {
            strategyMap.put(proxyStrategy.getCode(), proxyStrategy);
        }
    }

    @Override
    public ForestProxy acquire(ProxyStrategyEnum strategy, ProxyTypeEnum type) {
        ProxyStrategy proxyStrategy = strategyMap.get(strategy);
        if (Objects.isNull(proxyStrategy)) {
            throw new EruptWebApiRuntimeException("不支持的代理策略：" + strategy);
        }
        return proxyStrategy.acquire(type);
    }
}
