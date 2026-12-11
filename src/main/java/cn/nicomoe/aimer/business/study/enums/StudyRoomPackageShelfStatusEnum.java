package cn.nicomoe.aimer.business.study.enums;

import cn.nicomoe.aimer.enums.BaseEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Objects;

/**
 * 自习室套餐上下架状态
 */
@Getter
@RequiredArgsConstructor
public enum StudyRoomPackageShelfStatusEnum implements BaseEnum<Integer> {

    /**
     * 上架：在套餐库中展示
     */
    ON_SHELF(0, "上架"),

    /**
     * 下架：不在套餐库中展示
     */
    OFF_SHELF(1, "下架");

    private final Integer value;

    private final String description;

    /**
     * 是否上架
     */
    public static boolean isOnShelf(Integer value) {
        return Objects.equals(ON_SHELF.getValue(), value);
    }
}
