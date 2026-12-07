package cn.nicomoe.aimer.study.service.client.impl;

import cn.nicomoe.aimer.study.client.http.v1.StudyRoomDeviceClient;
import cn.nicomoe.aimer.study.model.dto.StudyRoomEspLightTurnClientReqDTO;
import cn.nicomoe.aimer.study.service.client.StudyRoomDeviceService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 设备域服务实现。
 */
@Service
@RequiredArgsConstructor
public class StudyRoomDeviceServiceImpl implements StudyRoomDeviceService {

    private final StudyRoomDeviceClient deviceClient;

    @Override
    public void espLightTurn(StudyRoomEspLightTurnClientReqDTO form) {
        deviceClient.espLightTurn(form);
    }
}
