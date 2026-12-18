package cn.nicomoe.aimer.proxy.strategy;

import cn.nicomoe.aimer.proxy.enums.ProxyStrategyEnum;
import cn.nicomoe.aimer.proxy.enums.ProxyTypeEnum;
import com.dtflys.forest.http.ForestProxy;

/**
 * 代理获取策略接口，不同代理厂商各自实现该接口。
 */
public interface ProxyStrategy {

    /**
     * 策略编码，用于标识代理厂商
     */
    ProxyStrategyEnum getCode();

    /**
     * 获取指定协议类型的最优代理，无可用代理时返回 null。
     *
     * @param type 代理协议类型
     */
    ForestProxy acquire(ProxyTypeEnum type);
}
