package cn.nicomoe.aimer.business.study.model.vo;

import cn.nicomoe.aimer.business.study.model.dto.StudyRoomPackageCatalogPackageTypeOptionDTO;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.util.List;

/**
 * 套餐类型筛选项响应视图。
 */
@Data
@AutoMapper(target = StudyRoomPackageCatalogPackageTypeOptionDTO.class)
public class StudyRoomPackageCatalogPackageTypeOptionVO {

    /**
     * 套餐类型名称
     */
    private String packageTypeName;

    /**
     * 套餐类型编码列表，查询时作为 packageType 一起提交
     */
    private List<Integer> packageTypeValues;
}
