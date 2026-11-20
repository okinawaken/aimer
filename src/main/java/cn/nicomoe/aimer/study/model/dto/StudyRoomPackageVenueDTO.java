package cn.nicomoe.aimer.study.model.dto;

import lombok.Data;

/**
 * 自习室套餐门店（门店筛选项 / 套餐可用门店）。
 */
@Data
public class StudyRoomPackageVenueDTO {

    /**
     * 门店 ID
     */
    private Long venueId;

    /**
     * 门店名称
     */
    private String venueName;

    /**
     * 覆盖该门店的套餐数量（可选，实时门店列表未返回时为空）
     */
    private Integer packageCount;
}
