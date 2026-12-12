package cn.nicomoe.aimer.business.study.model.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 套餐详情卡片。
 */
@Data
public class StudyRoomAiAssistantPackageDetailDTO {

    /**
     * 卡片类型，前端据此渲染
     */
    private Integer cardType;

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
     * 套餐类型名称
     */
    private String packageTypeStr;

    /**
     * 可用时长说明
     */
    private String consumeUseNumDesc;

    /**
     * 有效期说明
     */
    private String validTimeDesc;

    /**
     * 可用时段
     */
    private String settleHourDesc;

    /**
     * 可用门店/区域说明
     */
    private String useAreasDesc;

    /**
     * 当前售价（元）
     */
    private BigDecimal price;

    /**
     * 原价（元）
     */
    private BigDecimal originalPrice;

    /**
     * 限购数量
     */
    private Integer maxPerBuyNum;

    /**
     * 是否在售：0 在售，1 不在售
     */
    private Integer onSale;

    /**
     * 上下架状态：0 上架，1 下架
     */
    private Integer shelfStatus;

    /**
     * 可用门店
     */
    private List<StudyRoomAiAssistantVenueDTO> venues;

    /**
     * 价格来源：REALTIME / LOCAL
     */
    private String priceSource;

    /**
     * 实时详情不可用时的提示
     */
    private String warning;
}
