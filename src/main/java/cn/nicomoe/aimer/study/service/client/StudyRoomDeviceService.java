package cn.nicomoe.aimer.study.service.client;

import cn.nicomoe.aimer.study.model.dto.StudyRoomEspLightTurnClientReqDTO;

/**
 * 设备域服务：座位灯控。
 */
public interface StudyRoomDeviceService {

    /**
     * 座位灯控。
     */
    void espLightTurn(StudyRoomEspLightTurnClientReqDTO form);
}
