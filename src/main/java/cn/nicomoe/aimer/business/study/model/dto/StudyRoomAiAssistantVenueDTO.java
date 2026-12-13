package cn.nicomoe.aimer.business.study.model.dto;

import lombok.Data;

import java.util.List;

/**
 * 套餐可用门店（AI 卡片使用的精简结构）。
 */
@Data
public class StudyRoomAiAssistantVenueDTO {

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
     * 该门店的可用区域
     */
    private List<StudyRoomAiAssistantVenueAreaDTO> venueAreaList;
}
