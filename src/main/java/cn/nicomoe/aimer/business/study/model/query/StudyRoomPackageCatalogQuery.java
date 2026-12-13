package cn.nicomoe.aimer.business.study.model.query;

import com.fasterxml.jackson.annotation.JsonProperty;
import dev.langchain4j.model.output.structured.Description;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 自习室套餐记录查询条件
 */
@Data
public class StudyRoomPackageCatalogQuery implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 套餐名称（模糊匹配）
     */
    @Description(value = "套餐名称")
    @JsonProperty(required = false)
    private String packageName;

    /**
     * 套餐类型编码集合。同一展示名称可能对应多个历史编码（如 1 / 5 都叫「小时」），允许一次筛选多个
     */
    @Description(value = "套餐类型")
    @JsonProperty(required = false)
    private List<Integer> packageType;

    /**
     * 门店 ID（匹配套餐可用门店）
     */
    @Description(value = "门店 ID")
    @JsonProperty(required = false)
    private Long venueId;

    /**
     * 座位区域 ID 集合（匹配套餐可用座位区域）。同一区域名称可能对应多个门店下的区域 ID，允许一次筛选多个
     */
    @Description(value = "座位区域 ID 列表")
    @JsonProperty(required = false)
    private List<Long> venueAreaId;

    /**
     * 是否在售：0 在售，1 不在售
     */
    @Description(value = "是否在售")
    @JsonProperty(required = false)
    private Integer onSale;

    /**
     * 可用时长上限（小时）：筛选可用总小时数不超过该值的套餐；无法换算小时（如计次）的套餐不参与时长筛选
     */
    @Description(value = "可用小时上限，单位小时")
    @JsonProperty(required = false)
    private Integer maxTotalHours;

    /**
     * 套餐金额上限（元）：筛选套餐价格不超过该值的套餐；不传表示不限
     */
    @Description(value = "套餐金额上限，单位元")
    @JsonProperty(required = false)
    private BigDecimal maxPrice;
}
