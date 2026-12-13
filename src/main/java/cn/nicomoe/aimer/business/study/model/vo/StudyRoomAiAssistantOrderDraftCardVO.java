package cn.nicomoe.aimer.business.study.model.vo;

import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAiAssistantOrderDraftCardDTO;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.math.BigDecimal;

/**
 * AI 套餐助手订单草稿卡片视图（前端卡片直接下单时返回）。
 */
@Data
@AutoMapper(target = StudyRoomAiAssistantOrderDraftCardDTO.class)
public class StudyRoomAiAssistantOrderDraftCardVO {

    /**
     * 卡片类型，前端据此渲染
     */
    private Integer cardType;

    /**
     * 草稿 ID
     */
    private String draftId;

    /**
     * 套餐 ID
     */
    private Long packageId;

    /**
     * 套餐名称
     */
    private String packageName;

    /**
     * 套餐类型编码
     */
    private Integer packageType;

    /**
     * 门店 ID
     */
    private Long venueId;

    /**
     * 门店名称
     */
    private String venueName;

    /**
     * 购买数量
     */
    private Integer purchaseNum;

    /**
     * 单价（元）
     */
    private BigDecimal unitPrice;

    /**
     * 合计金额（元）
     */
    private BigDecimal totalPrice;
}
