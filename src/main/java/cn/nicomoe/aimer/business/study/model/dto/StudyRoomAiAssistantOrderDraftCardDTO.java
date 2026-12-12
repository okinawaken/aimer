package cn.nicomoe.aimer.business.study.model.dto;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 订单草稿卡片。
 */
@Data
public class StudyRoomAiAssistantOrderDraftCardDTO {

    /**
     * 卡片类型，前端据此渲染
     */
    private Integer cardType;

    /**
     * 草稿 ID
     */
    private String draftId;

    /**
     * 一次性确认令牌
     */
    private String confirmToken;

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

    /**
     * 执行身份名称
     */
    private String identityName;

    /**
     * 执行身份手机号
     */
    private String identityMobile;

    /**
     * 数量被限购调整时的提示
     */
    private String quantityNote;
}
