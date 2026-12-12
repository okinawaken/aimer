package cn.nicomoe.aimer.business.study.model.dto;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 我的订单精简项（AI 工具返回）。
 */
@Data
public class StudyRoomAiAssistantOrderSummaryDTO {

    /**
     * 订单 ID
     */
    private Long id;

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

    /**
     * 支付状态名称
     */
    private String payStateStr;

    /**
     * 创建时间
     */
    private String createTimeStr;
}
