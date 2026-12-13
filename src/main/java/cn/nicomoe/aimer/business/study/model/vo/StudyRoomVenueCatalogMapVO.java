package cn.nicomoe.aimer.business.study.model.vo;

import cn.nicomoe.aimer.business.study.model.dto.StudyRoomVenueCatalogMapDTO;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

/**
 * 地图标注用的门店响应视图
 */
@Data
@AutoMapper(target = StudyRoomVenueCatalogMapDTO.class)
public class StudyRoomVenueCatalogMapVO {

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
