package cn.nicomoe.aimer.business.study.service.client;

import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserReserveListClientRespDTO;

/**
 * 预约域（显式 token 上下文）：基于 v3 客户端，token 由调用方传入，供无登录上下文的线程使用。
 */
public interface StudyRoomReserveV3ClientService {

    /**
     * 我的预约列表（指定 token）。
     */
    StudyRoomUserReserveListClientRespDTO userReserveList(String token);
}
