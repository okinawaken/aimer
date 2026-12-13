package cn.nicomoe.aimer.business.study.service.client.impl;

import cn.nicomoe.aimer.business.study.client.StudyRoomSignV2Client;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomIndexClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomIndexClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomSignOutClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomSignOutClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomSignSeatListClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomSignSeatQueryClientReqDTO;
import cn.nicomoe.aimer.business.study.service.client.StudyRoomSignV2ClientService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 签到域（显式用户上下文）实现：仅依赖 v2 客户端。
 */
@Service
@RequiredArgsConstructor
public class StudyRoomSignV2ClientServiceImpl implements StudyRoomSignV2ClientService {

    private final StudyRoomSignV2Client signV2Client;

    @Override
    public StudyRoomIndexClientRespDTO studyIndex(Long userId, StudyRoomIndexClientReqDTO form) {
        return signV2Client.studyIndex(form.getCurrentLng(), form.getCurrentLat(), form.getVenueId(), form.getBssid(), form.getSsid(), userId).getData();
    }

    @Override
    public StudyRoomSignSeatListClientRespDTO studySeatList(Long userId, StudyRoomSignSeatQueryClientReqDTO form) {
        return signV2Client.studySeatList(form, userId).getData();
    }

    @Override
    public StudyRoomSignOutClientRespDTO studySignOut(Long userId, StudyRoomSignOutClientReqDTO form) {
        return signV2Client.studySignOut(form, userId).getData();
    }
}
