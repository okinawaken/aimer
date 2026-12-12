package cn.nicomoe.aimer.business.study.model.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 套餐列表项（AI 搜索工具返回）。
 */
@Data
public class StudyRoomAiAssistantPackageItemDTO {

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
     * 可用时长说明（原始文案，由模型自行理解）
     */
    private String consumeUseNumDesc;

    /**
     * 实际售价（元）
     */
    private BigDecimal price;

    /**
     * 原价（元）
     */
    private BigDecimal originalPrice;

    /**
     * 每小时价格（元/小时）
     */
    private BigDecimal priceHour;

    /**
     * 限购数量
     */
    private Integer maxPerBuyNum;

    /**
     * 可用门店列表
     */
    private List<StudyRoomAiAssistantVenueDTO> venues;
}
