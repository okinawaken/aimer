package cn.nicomoe.aimer.business.study.model.dto;

import cn.nicomoe.aimer.business.study.enums.StudyRoomAiAssistantDraftStatusEnum;
import lombok.Data;

/**
 * 草稿状态：VALID 可确认、EXPIRED 已过期、CONFIRMED 已下单。
 */
@Data
public class StudyRoomAiAssistantDraftStatusDTO {

    /**
     * 草稿状态值，见 {@link StudyRoomAiAssistantDraftStatusEnum}
     */
    private Integer status;

    /**
     * 已确认时的订单信息
     */
    private StudyRoomAiAssistantOrderResultDTO order;
}
