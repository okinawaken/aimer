package cn.nicomoe.aimer.business.study.model.dto;

import lombok.Data;

import java.util.List;

/**
 * 套餐类型筛选项：类型名称 + 对应的编码列表（同名可能对应多个历史编码）。
 */
@Data
public class StudyRoomPackageCatalogPackageTypeOptionDTO {

    /**
     * 套餐类型名称
     */
    private String packageTypeName;

    /**
     * 套餐类型编码列表，查询时作为 packageType 一起提交
     */
    private List<Integer> packageTypeValues;
}
