package cn.nicomoe.aimer.business.study.model.dto;

import lombok.Data;

import java.util.List;

/**
 * 我的订单列表卡片。
 */
@Data
public class StudyRoomAiAssistantOrderListDTO {

    /**
     * 卡片类型，前端据此渲染
     */
    private Integer cardType;

    /**
     * 订单列表
     */
    private List<StudyRoomAiAssistantOrderSummaryDTO> items;
}
