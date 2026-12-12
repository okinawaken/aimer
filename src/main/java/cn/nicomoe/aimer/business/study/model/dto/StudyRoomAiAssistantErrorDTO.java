package cn.nicomoe.aimer.business.study.model.dto;

import lombok.Data;

/**
 * 工具执行失败时的统一返回，模型据此向用户解释，不得编造成功。
 */
@Data
public class StudyRoomAiAssistantErrorDTO {

    /**
     * 卡片类型，见 {@link cn.nicomoe.aimer.business.study.enums.StudyRoomAiAssistantCardTypeEnum}
     */
    private Integer cardType;

    /**
     * 失败原因
     */
    private String message;
}
