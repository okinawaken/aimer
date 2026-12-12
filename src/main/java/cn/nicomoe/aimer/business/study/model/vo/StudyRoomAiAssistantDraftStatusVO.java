package cn.nicomoe.aimer.business.study.model.vo;

import cn.nicomoe.aimer.business.study.enums.StudyRoomAiAssistantDraftStatusEnum;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAiAssistantDraftStatusDTO;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

/**
 * AI 套餐助手订单草稿状态视图。
 */
@Data
@AutoMapper(target = StudyRoomAiAssistantDraftStatusDTO.class)
public class StudyRoomAiAssistantDraftStatusVO {

    /**
     * 草稿状态值，见 {@link StudyRoomAiAssistantDraftStatusEnum}
     */
    private Integer status;

    /**
     * 已确认时的订单信息
     */
    private StudyRoomAiAssistantOrderResultVO order;
}
