package cn.nicomoe.aimer.business.study.model.dto;

import lombok.Data;

/**
 * 生成订单草稿请求。
 */
@Data
public class StudyRoomAiAssistantOrderDraftReqDTO {

    /**
     * 套餐 ID
     */
    private Long packageId;

    /**
     * 门店 ID
     */
    private Long venueId;

    /**
     * 购买数量，为空时按 1 处理
     */
    private Integer purchaseNum;

    /**
     * 会话 ID，仅「AI 套餐助手」页面的会话允许生成草稿
     */
    private Long chatId;
}
