package cn.nicomoe.aimer.business.study.model.vo;

import cn.nicomoe.aimer.business.study.model.dto.StudyRoomVenueCatalogAreaSeatClientRespDTO;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

/**
 * 区域与座位号
 */
@Data
@AutoMapper(target = StudyRoomVenueCatalogAreaSeatClientRespDTO.class)
public class StudyRoomVenueCatalogAreaSeatVO {

    /**
     * 区域名称
     */
    private String areaName;

    /**
     * 座位号
     */
    private String seatNumber;

}
