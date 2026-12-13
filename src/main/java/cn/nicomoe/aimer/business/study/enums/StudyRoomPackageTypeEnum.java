package cn.nicomoe.aimer.business.study.enums;

import cn.nicomoe.aimer.enums.BaseEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Objects;

/**
 * 自习室套餐类型
 */
@Getter
@RequiredArgsConstructor
public enum StudyRoomPackageTypeEnum implements BaseEnum<Integer> {

    /**
     * 小时
     */
    HOUR(5, "小时卡"),

    /**
     * 包天
     */
    DAY(6, "天卡"),

    /**
     * 计次
     */
    COUNT(4, "次卡"),

    /**
     * 包月
     */
    MONTH(7, "月卡"),

    /**
     * 季卡
     */
    QUARTER(-703, "季卡"),

    /**
     * 半年卡
     */
    HALF_YEAR(-706, "半年卡"),

    /**
     * 年卡
     */
    YEAR(-712, "年卡"),

    /**
     * 小时（旧版小程序编码，等同于 {@link #HOUR}）
     */
    LEGACY_HOUR(1, "小时卡"),

    /**
     * 包天（旧版小程序编码 2，上游展示为「天」，等同于 {@link #DAY}）
     */
    LEGACY_DAY(2, "天卡"),

    /**
     * 包月（旧版小程序编码 3，上游展示为「月」，等同于 {@link #MONTH}）
     */
    LEGACY_MONTH(3, "月卡");

    private final Integer value;

    private final String description;

    /**
     * 根据类型编码获取枚举，未知编码返回 null
     */
    public static StudyRoomPackageTypeEnum getByValue(Integer value) {
        for (StudyRoomPackageTypeEnum packageType : values()) {
            if (Objects.equals(packageType.getValue(), value)) {
                return packageType;
            }
        }
        return null;
    }
}
