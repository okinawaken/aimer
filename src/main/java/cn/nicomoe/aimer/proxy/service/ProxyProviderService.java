package cn.nicomoe.aimer.proxy.service;

import cn.nicomoe.aimer.proxy.enums.ProxyStrategyEnum;
import cn.nicomoe.aimer.proxy.enums.ProxyTypeEnum;
import com.dtflys.forest.http.ForestProxy;

/**
 * 代理提供者
 */
public interface ProxyProviderService {

    /**
     * 获取指定策略及协议类型的代理，无可用代理时返回 null
     *
     * @param strategy 代理策略
     * @param type     代理协议类型
     */
    ForestProxy acquire(ProxyStrategyEnum strategy, ProxyTypeEnum type);
}
