package cn.nicomoe.aimer.business.study.model.dto;

import lombok.Data;

import java.util.List;

/**
 * 门店列表卡片。
 */
@Data
public class StudyRoomAiAssistantVenueListDTO {

    /**
     * 卡片类型，前端据此渲染
     */
    private Integer cardType;

    /**
     * 门店列表
     */
    private List<StudyRoomAiAssistantVenueDTO> items;
}
