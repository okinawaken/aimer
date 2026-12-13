package cn.nicomoe.aimer.business.study.service.client;

import cn.nicomoe.aimer.business.study.model.dto.StudyRoomEspLightTurnClientReqDTO;

/**
 * 设备域服务：座位灯控。
 */
public interface StudyRoomDeviceClientService {

    /**
     * 座位灯控。
     */
    void espLightTurn(StudyRoomEspLightTurnClientReqDTO form);
}
