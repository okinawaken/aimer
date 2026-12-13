package cn.nicomoe.aimer.business.study.model.vo;

import cn.nicomoe.aimer.business.study.model.dto.StudyRoomPackageCatalogFilterOptionsDTO;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.util.List;

/**
 * 套餐筛选可选项响应视图。
 */
@Data
@AutoMapper(target = StudyRoomPackageCatalogFilterOptionsDTO.class)
public class StudyRoomPackageCatalogFilterOptionsVO {

    /**
     * 套餐类型筛选项（同名可能对应多个历史编码）
     */
    private List<StudyRoomPackageCatalogPackageTypeOptionVO> packageTypes;

    /**
     * 可用时长上限选项（小时筛选值 + 换算后的展示文案）
     */
    private List<StudyRoomPackageCatalogDurationOptionVO> durations;

    /**
     * 门店与座位区域
     */
    private List<StudyRoomPackageCatalogVenueVO> venues;
}
