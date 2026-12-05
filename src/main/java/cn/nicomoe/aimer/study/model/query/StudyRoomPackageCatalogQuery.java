package cn.nicomoe.aimer.study.model.query;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 自习室套餐记录查询条件
 */
@Data
public class StudyRoomPackageCatalogQuery implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 套餐 ID（精确匹配）
     */
    private Long packageId;

    /**
     * 套餐名称（模糊匹配）
     */
    private String packageName;

    /**
     * 套餐类型编码集合。同一展示名称可能对应多个历史编码（如 1 / 5 都叫「小时」），允许一次筛选多个
     */
    private List<Integer> packageType;

    /**
     * 门店 ID（匹配套餐可用门店）
     */
    private Long venueId;

    /**
     * 座位区域 ID 集合（匹配套餐可用座位区域）。同一区域名称可能对应多个门店下的区域 ID，允许一次筛选多个
     */
    private List<Long> venueAreaId;

    /**
     * 上下架状态：0 上架，1 下架
     */
    private Integer shelfStatus;

    /**
     * 是否在售：0 在售，1 不在售
     */
    private Integer onSale;
}
