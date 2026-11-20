package cn.nicomoe.aimer.study.model.vo;

import cn.nicomoe.aimer.study.model.dto.StudyRoomPackageCatalogStatsDTO;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.util.List;

/**
 * 自习室套餐库统计响应视图（总览卡片与类型筛选项）。
 */
@Data
@AutoMapper(target = StudyRoomPackageCatalogStatsDTO.class)
public class StudyRoomPackageCatalogStatsVO {

    /**
     * 套餐总数
     */
    private Long total;

    /**
     * 按套餐类型统计
     */
    private List<StudyRoomPackageCatalogTypeCountVO> typeCounts;
}
