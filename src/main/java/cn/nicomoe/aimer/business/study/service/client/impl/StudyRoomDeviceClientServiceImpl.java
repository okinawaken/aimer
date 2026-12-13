package cn.nicomoe.aimer.business.study.service.client.impl;

import cn.nicomoe.aimer.business.study.client.StudyRoomDeviceClient;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomEspLightTurnClientReqDTO;
import cn.nicomoe.aimer.business.study.service.client.StudyRoomDeviceClientService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 设备域服务实现。
 */
@Service
@RequiredArgsConstructor
public class StudyRoomDeviceClientServiceImpl implements StudyRoomDeviceClientService {

    private final StudyRoomDeviceClient deviceClient;

    @Override
    public void espLightTurn(StudyRoomEspLightTurnClientReqDTO form) {
        deviceClient.espLightTurn(form);
    }
}
