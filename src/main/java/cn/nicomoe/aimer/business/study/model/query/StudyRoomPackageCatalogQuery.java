package cn.nicomoe.aimer.business.study.model.query;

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
     * 套餐名称（模糊匹配）
     */
    private String packageName;

    /**
     * 可用时长说明（精确匹配），如“30小时”“3天”，取值来自可用时长筛选项接口
     */
    private String consumeUseNumDesc;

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
     * 是否在售：0 在售，1 不在售
     */
    private Integer onSale;
}
