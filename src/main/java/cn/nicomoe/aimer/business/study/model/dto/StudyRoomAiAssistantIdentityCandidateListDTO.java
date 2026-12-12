package cn.nicomoe.aimer.business.study.model.dto;

import lombok.Data;

import java.util.List;

/**
 * 身份搜索结果卡片。
 */
@Data
public class StudyRoomAiAssistantIdentityCandidateListDTO {

    /**
     * 卡片类型，前端据此渲染
     */
    private Integer cardType;

    /**
     * 候选身份
     */
    private List<StudyRoomAiAssistantIdentityCandidateDTO> items;
}
