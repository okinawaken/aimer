package cn.nicomoe.aimer.business.study.service.client;

import cn.nicomoe.aimer.business.study.model.dto.StudyRoomVenueClientRespDTO;

/**
 * 门店域（显式用户上下文）：基于 v2 客户端，用户 ID 由调用方传入，供定时任务等无登录上下文的线程使用。
 */
public interface StudyRoomVenueV2ClientService {

    /**
     * 门店详情（指定用户）。
     */
    StudyRoomVenueClientRespDTO reserveVenueDetail(Long userId, Long venueId);
}
