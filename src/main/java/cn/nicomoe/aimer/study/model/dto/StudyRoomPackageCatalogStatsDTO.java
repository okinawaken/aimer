package cn.nicomoe.aimer.study.model.dto;

import lombok.Data;

import java.util.List;

/**
 * 自习室套餐库统计（总览卡片与类型筛选项）。
 */
@Data
public class StudyRoomPackageCatalogStatsDTO {

    /**
     * 套餐总数
     */
    private Long total;

    /**
     * 按套餐类型统计
     */
    private List<StudyRoomPackageCatalogTypeCountDTO> typeCounts;
}
