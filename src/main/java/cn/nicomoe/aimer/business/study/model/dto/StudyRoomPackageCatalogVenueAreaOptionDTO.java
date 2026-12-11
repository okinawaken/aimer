package cn.nicomoe.aimer.business.study.model.dto;

import lombok.Data;

/**
 * 套餐库门店与座位区域筛选项（扁平查询投影）。
 */
@Data
public class StudyRoomPackageCatalogVenueAreaOptionDTO {

    /**
     * 门店 ID
     */
    private Long venueId;

    /**
     * 门店名称
     */
    private String venueName;

    /**
     * 座位区域 ID
     */
    private Long areaId;

    /**
     * 座位区域名称
     */
    private String areaName;
}
