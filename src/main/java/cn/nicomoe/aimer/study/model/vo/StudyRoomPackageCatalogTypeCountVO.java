package cn.nicomoe.aimer.study.model.vo;

import cn.nicomoe.aimer.study.model.dto.StudyRoomPackageCatalogTypeCountDTO;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

/**
 * 自习室套餐类型统计响应视图。
 */
@Data
@AutoMapper(target = StudyRoomPackageCatalogTypeCountDTO.class)
public class StudyRoomPackageCatalogTypeCountVO {

    /**
     * 套餐类型编码
     */
    private Integer packageType;

    /**
     * 套餐类型名称
     */
    private String packageTypeStr;

    /**
     * 套餐数量
     */
    private Long count;
}
