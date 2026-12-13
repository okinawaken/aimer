package cn.nicomoe.aimer.business.study.model.dto;

import lombok.Data;

import java.util.List;

/**
 * 套餐筛选可选项：套餐类型编码、可用时长、门店与座位区域，前端与 AI 助手共用。
 */
@Data
public class StudyRoomPackageCatalogFilterOptionsDTO {

    /**
     * 套餐类型筛选项（同名可能对应多个历史编码）
     */
    private List<StudyRoomPackageCatalogPackageTypeOptionDTO> packageTypes;

    /**
     * 可用时长上限选项（小时筛选值 + 换算后的展示文案）
     */
    private List<StudyRoomPackageCatalogDurationOptionDTO> durations;

    /**
     * 门店与座位区域
     */
    private List<StudyRoomPackageCatalogVenueDTO> venues;
}
