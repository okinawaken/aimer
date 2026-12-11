package cn.nicomoe.aimer.business.study.model.vo;

import cn.nicomoe.aimer.business.study.model.dto.StudyRoomPackageCatalogStatsDTO;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

/**
 * 自习室套餐库统计响应视图（总览卡片）。
 */
@Data
@AutoMapper(target = StudyRoomPackageCatalogStatsDTO.class)
public class StudyRoomPackageCatalogStatsVO {

    /**
     * 套餐总数
     */
    private Long total;
}
