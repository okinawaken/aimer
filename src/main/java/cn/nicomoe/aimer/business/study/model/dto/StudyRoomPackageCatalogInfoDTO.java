package cn.nicomoe.aimer.business.study.model.dto;

import cn.nicomoe.aimer.business.study.model.vo.StudyRoomPackageCatalogInfoVO;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 自习室套餐记录（记录行 + 详情接口使用的门店列表），在 Service 与 Controller 之间传递。
 */
@Data
@AutoMapper(target = StudyRoomPackageCatalogInfoVO.class)
public class StudyRoomPackageCatalogInfoDTO {

    /**
     * 主键
     */
    private Long id;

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
     * 上下架状态：0 上架，1 下架
     */
    private Integer shelfStatus;

    /**
     * 是否在售：0 在售，1 不在售
     */
    private Integer onSale;

    /**
     * 实际售价（元）
     */
    private BigDecimal price;

    /**
     * 原价（元）
     */
    private BigDecimal originalPrice;

    /**
     * 可用时长说明，取自上游详情接口的 consumeUseNumDesc，如“30小时”“3天”“1月(请假5天)”
     */
    private String consumeUseNumDesc;

    /**
     * 可用总小时数，按可用时长说明换算；0 表示无法换算（如计次）
     */
    private Integer totalHours;

    /**
     * 限购数量，取自上游详情接口的 maxPerBuyNum
     */
    private Integer maxPerBuyNum;

    /**
     * 可用门店数量
     */
    private Integer venueCount;

    /**
     * 可用门店列表（仅详情查询时填充，门店内包含可用座位区域）
     */
    private List<StudyRoomPackageCatalogVenueDTO> venueList;

    /**
     * 创建时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updateTime;
}
