package cn.nicomoe.aimer.business.study.model.dto;

import lombok.Data;

/**
 * 套餐库可用时长筛选项：hours 为筛选值（小时），label 为换算后的展示文案。
 */
@Data
public class StudyRoomPackageCatalogDurationOptionDTO {

    /**
     * 可用时长上限（小时），作为 maxTotalHours 筛选值
     */
    private Integer hours;

    /**
     * 展示文案，如「12 小时以内」「3 天以内」「2 个月以内」
     */
    private String label;
}
