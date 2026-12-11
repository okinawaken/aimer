package cn.nicomoe.aimer.business.study.enums;

import cn.nicomoe.aimer.enums.BaseEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Objects;

/**
 * 自习室套餐在售状态
 */
@Getter
@RequiredArgsConstructor
public enum StudyRoomPackageOnSaleStatusEnum implements BaseEnum<Integer> {

    /**
     * 在售
     */
    ON_SALE(0, "在售"),

    /**
     * 不在售
     */
    NOT_ON_SALE(1, "不在售");

    private final Integer value;

    private final String description;

    /**
     * 是否在售
     */
    public static boolean isOnSale(Integer value) {
        return Objects.equals(ON_SALE.getValue(), value);
    }
}
