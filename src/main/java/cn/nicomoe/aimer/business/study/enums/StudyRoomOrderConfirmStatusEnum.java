package cn.nicomoe.aimer.business.study.enums;

import cn.nicomoe.aimer.enums.BaseEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 自习室下单确认记录状态：成功、失败两种终态
 */
@Getter
@RequiredArgsConstructor
public enum StudyRoomOrderConfirmStatusEnum implements BaseEnum<Integer> {

    /**
     * 下单成功，上游返回订单
     */
    SUCCESS(0, "成功"),

    /**
     * 下单失败
     */
    FAILED(1, "失败");

    private final Integer value;

    private final String description;
}
