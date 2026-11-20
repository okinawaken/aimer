package cn.nicomoe.aimer.study.model.dto;

import lombok.Data;

/**
 * 自习室套餐类型统计项。
 */
@Data
public class StudyRoomPackageCatalogTypeCountDTO {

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
