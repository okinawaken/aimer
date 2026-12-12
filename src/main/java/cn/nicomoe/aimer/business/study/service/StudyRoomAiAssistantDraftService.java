package cn.nicomoe.aimer.business.study.service;

import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAiAssistantConfirmReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAiAssistantDraftStatusDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAiAssistantOrderDraftCardDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAiAssistantOrderDraftReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAiAssistantOrderResultDTO;

/**
 * AI 订单草稿：生成、查询状态与确认下单。
 */
public interface StudyRoomAiAssistantDraftService {

    /**
     * 生成订单草稿（只读校验，不产生订单）。
     */
    StudyRoomAiAssistantOrderDraftCardDTO create(Long userId, StudyRoomAiAssistantOrderDraftReqDTO req);

    /**
     * 查询草稿状态：有效 / 过期 / 已确认。
     */
    StudyRoomAiAssistantDraftStatusDTO status(Long userId, String draftId);

    /**
     * 用户点击确认后重新核验并创建订单。
     */
    StudyRoomAiAssistantOrderResultDTO confirm(Long userId, StudyRoomAiAssistantConfirmReqDTO req);
}
