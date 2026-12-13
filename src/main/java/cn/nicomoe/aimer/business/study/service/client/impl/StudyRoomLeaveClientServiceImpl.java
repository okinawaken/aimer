package cn.nicomoe.aimer.business.study.service.client.impl;

import cn.nicomoe.aimer.business.study.client.StudyRoomLeaveClient;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserLeaveCancelClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserLeaveConfirmClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserLeaveEnterClientRespDTO;
import cn.nicomoe.aimer.business.study.service.client.StudyRoomLeaveClientService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class StudyRoomLeaveClientServiceImpl implements StudyRoomLeaveClientService {

    private final StudyRoomLeaveClient leaveClient;

    @Override
    public StudyRoomUserLeaveEnterClientRespDTO userLeaveEnter(Long userPackageId) {
        return leaveClient.userLeaveEnter(userPackageId).getData();
    }

    @Override
    public Integer userLeaveConfirm(StudyRoomUserLeaveConfirmClientReqDTO form) {
        return leaveClient.userLeaveConfirm(form).getData();
    }

    @Override
    public Integer userLeaveCancel(StudyRoomUserLeaveCancelClientReqDTO form) {
        return leaveClient.userLeaveCancel(form).getData();
    }
}
