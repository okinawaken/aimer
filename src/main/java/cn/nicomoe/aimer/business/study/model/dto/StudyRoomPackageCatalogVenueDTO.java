package cn.nicomoe.aimer.business.study.model.dto;

import lombok.Data;

import java.util.List;

/**
 * 自习室套餐库门店（套餐详情返回，门店内包含可用座位区域）。
 */
@Data
public class StudyRoomPackageCatalogVenueDTO {

    /**
     * 门店 ID
     */
    private Long venueId;

    /**
     * 门店名称
     */
    private String venueName;

    /**
     * 可用座位区域
     */
    private List<StudyRoomPackageCatalogVenueAreaDTO> venueAreaList;
}
