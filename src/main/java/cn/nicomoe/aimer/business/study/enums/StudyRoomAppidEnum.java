package cn.nicomoe.aimer.business.study.enums;

import cn.nicomoe.aimer.enums.BaseEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Objects;

/**
 * 自习室小程序 appid，前端从该枚举生成固定下拉列表
 */
@Getter
@RequiredArgsConstructor
public enum StudyRoomAppidEnum implements BaseEnum<String> {

    /**
     * 时不我待自习馆
     */
    SHI_BU_WO_DAI("wx97ec90d8480be46e", "时不我待"),

    /**
     * 积木自习室
     */
    JI_MU("wx52c46355af3bb3b5", "积木自习室"),

    /**
     * 1家自习社
     */
    YI_JIA("wx408a91b28f437caa", "1家自习社"),

    /**
     * 拾光沉浸自习馆
     */
    SHI_GUANG("wx11a0f5a3e8ff2b99", "拾光沉浸自习馆"),

    /**
     * 壹心空间自习室
     */
    YI_XIN("wx4c0b66b98edd19cd", "壹心空间自习室"),

    /**
     * 天空之城自习室
     */
    TIAN_KONG_ZHI_CHENG("wx524aec3c73c29a64", "天空之城自习室");

    private final String value;

    private final String description;

    /**
     * 根据 appid 获取枚举，未知 appid 返回 null
     */
    public static StudyRoomAppidEnum getByValue(String appid) {
        for (StudyRoomAppidEnum appidEnum : values()) {
            if (Objects.equals(appidEnum.getValue(), appid)) {
                return appidEnum;
            }
        }
        return null;
    }

    /**
     * 根据 appid 获取枚举，未知 appid 返回指定的默认值
     */
    public static StudyRoomAppidEnum getByValueOrDefault(String appid, StudyRoomAppidEnum defaultValue) {
        for (StudyRoomAppidEnum appidEnum : values()) {
            if (Objects.equals(appidEnum.getValue(), appid)) {
                return appidEnum;
            }
        }
        return defaultValue;
    }
}
