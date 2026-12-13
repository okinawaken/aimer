package cn.nicomoe.aimer.business.study.service.client.impl;

import cn.nicomoe.aimer.business.study.client.StudyRoomReserveV2Client;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomReserveCheckClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomReserveConfirmClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomReserveConfirmClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomReserveDateClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomSeatMapClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomSeatQueryClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserReserveListClientRespDTO;
import cn.nicomoe.aimer.business.study.service.client.StudyRoomReserveV2ClientService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 预约域（显式用户上下文）实现：仅依赖 v2 客户端。
 */
@Service
@RequiredArgsConstructor
public class StudyRoomReserveV2ClientServiceImpl implements StudyRoomReserveV2ClientService {

    private final StudyRoomReserveV2Client reserveV2Client;

    @Override
    public StudyRoomReserveCheckClientRespDTO reserveCheck(Long userId) {
        return reserveV2Client.reserveCheck(userId).getData();
    }

    @Override
    public StudyRoomReserveDateClientRespDTO reserveDateList(Long userId, Long venueId) {
        return reserveV2Client.reserveDateList(venueId, userId).getData();
    }

    @Override
    public StudyRoomSeatMapClientRespDTO reserveV2SeatList(Long userId, StudyRoomSeatQueryClientReqDTO form) {
        return reserveV2Client.reserveV2SeatList(form, userId).getData();
    }

    @Override
    public StudyRoomReserveConfirmClientRespDTO reserveV2SeatConfirm(Long userId, StudyRoomReserveConfirmClientReqDTO form) {
        return reserveV2Client.reserveV2SeatConfirm(form, userId).getData();
    }

    @Override
    public StudyRoomUserReserveListClientRespDTO userReserveList(Long userId) {
        return reserveV2Client.userReserveList(userId).getData();
    }
}
