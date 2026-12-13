package cn.nicomoe.aimer.business.notify.enums;

import cn.hutool.core.util.StrUtil;
import cn.nicomoe.aimer.enums.BaseEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Objects;

/**
 * Bark 推送地址白名单：仅允许向白名单内的主机推送，防止任意地址请求（SSRF）。
 */
@Getter
@RequiredArgsConstructor
public enum BarkUrlWhitelistEnum implements BaseEnum<String> {

    /**
     * Bark 官方推送服务
     */
    API_DAY_APP("api.day.app", "Bark 官方服务");

    private final String value;

    private final String description;

    /**
     * 判断主机是否在白名单内，忽略大小写，未知主机返回 false
     */
    public static boolean isAllowed(String host) {
        return Objects.nonNull(getByHost(host));
    }

    /**
     * 根据主机获取白名单枚举，未知主机返回 null
     */
    public static BarkUrlWhitelistEnum getByHost(String host) {
        if (StrUtil.isBlank(host)) {
            return null;
        }
        for (BarkUrlWhitelistEnum whitelistEnum : values()) {
            if (StrUtil.equalsIgnoreCase(whitelistEnum.getValue(), host)) {
                return whitelistEnum;
            }
        }
        return null;
    }
}
