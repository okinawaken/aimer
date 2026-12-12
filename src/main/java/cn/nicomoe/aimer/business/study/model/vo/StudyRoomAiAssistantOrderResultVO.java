package cn.nicomoe.aimer.business.study.model.vo;

import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAiAssistantOrderResultDTO;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.math.BigDecimal;

/**
 * AI 套餐助手订单结果视图（确认下单接口返回）。
 */
@Data
@AutoMapper(target = StudyRoomAiAssistantOrderResultDTO.class)
public class StudyRoomAiAssistantOrderResultVO {

    /**
     * 订单 ID
     */
    private Long id;

    /**
     * 用户订单 ID
     */
    private Long userOrderId;

    /**
     * 订单 ID（上游另一标识）
     */
    private Long orderId;

    /**
     * 订单号
     */
    private String orderNumber;

    /**
     * 套餐名称
     */
    private String packageName;

    /**
     * 应付金额（元）
     */
    private BigDecimal payPrice;
}
