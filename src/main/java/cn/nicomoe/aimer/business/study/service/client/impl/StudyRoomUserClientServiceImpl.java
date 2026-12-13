package cn.nicomoe.aimer.business.study.service.client.impl;

import cn.nicomoe.aimer.business.study.client.StudyRoomUserClient;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUpdateUserInfoClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserDetailClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserFeeClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserIndexClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserSignListClientRespDTO;
import cn.nicomoe.aimer.business.study.service.client.StudyRoomUserClientService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class StudyRoomUserClientServiceImpl implements StudyRoomUserClientService {

    private final StudyRoomUserClient userClient;

    @Override
    public StudyRoomUserIndexClientRespDTO userIndex() {
        return userClient.userIndex().getData();
    }

    @Override
    public StudyRoomUserDetailClientRespDTO userDetail() {
        return userClient.userDetail().getData();
    }

    @Override
    public StudyRoomUserFeeClientRespDTO userFee() {
        return userClient.userFee().getData();
    }

    @Override
    public Integer updateUserInfo(StudyRoomUpdateUserInfoClientReqDTO form) {
        return userClient.updateUserInfo(form).getData();
    }

    @Override
    public StudyRoomUserSignListClientRespDTO userSignList(Long id) {
        return userClient.userSignList(id).getData();
    }

    @Override
    public StudyRoomUserSignListClientRespDTO userSignListMore() {
        return userClient.userSignListMore().getData();
    }
}
