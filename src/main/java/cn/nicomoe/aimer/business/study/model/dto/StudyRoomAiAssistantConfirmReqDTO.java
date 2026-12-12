package cn.nicomoe.aimer.business.study.model.dto;

import lombok.Data;

/**
 * 确认下单请求。
 */
@Data
public class StudyRoomAiAssistantConfirmReqDTO {

    /**
     * 草稿 ID
     */
    private String draftId;

    /**
     * 一次性确认令牌
     */
    private String confirmToken;
}
