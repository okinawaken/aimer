package cn.nicomoe.aimer.business.study.model.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

/**
 * 区域与座位号
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class StudyRoomVenueCatalogAreaSeatClientRespDTO {

    /**
     * 区域名称
     */
    private String areaName;

    /**
     * 座位号
     */
    private String seatNumber;

}
