package cn.nicomoe.aimer.business.study.model.dto;

import lombok.Data;

/**
 * 地图标注用的门店基础信息，在 Service 与 Controller 之间传递。
 */
@Data
public class StudyRoomVenueCatalogMapDTO {

    /**
     * 主键
     */
    private Long id;

    /**
     * 门店 ID
     */
    private Long venueId;

    /**
     * 门店名称
     */
    private String venueName;

    /**
     * 门店地址
     */
    private String venueAddress;

    /**
     * 纬度
     */
    private Double venueLat;

    /**
     * 经度
     */
    private Double venueLng;
}
