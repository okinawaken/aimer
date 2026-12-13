package cn.nicomoe.aimer.business.study.service.client.impl;

import cn.nicomoe.aimer.business.study.client.StudyRoomReserveClient;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAreaSelectClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomReserveAnotherCheckClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomReserveCheckClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomReserveConfirmClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomReserveConfirmClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomReserveConfirmV1ClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomReserveDateClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomReserveIndexClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomSeatMapClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomSeatQueryClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomSeatQueryV1ClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserReserveCancelClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserReserveCancelTipClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserReserveListClientRespDTO;
import cn.nicomoe.aimer.business.study.model.query.StudyRoomReserveIndexQuery;
import cn.nicomoe.aimer.business.study.service.client.StudyRoomReserveClientService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 预约域透传服务实现：仅依赖预约客户端。
 */
@Service
@RequiredArgsConstructor
public class StudyRoomReserveClientServiceImpl implements StudyRoomReserveClientService {

    private final StudyRoomReserveClient reserveClient;

    @Override
    public StudyRoomReserveCheckClientRespDTO reserveCheck() {
        return reserveClient.reserveCheck().getData();
    }

    @Override
    public StudyRoomReserveIndexClientRespDTO reserveIndex(StudyRoomReserveIndexQuery query) {
        return reserveClient.reserveIndex(query.getCurrentLng(), query.getCurrentLat(), query.getVenueName(), query.getChannelBili(), query.getAreaId()).getData();
    }

    @Override
    public StudyRoomAreaSelectClientRespDTO reserveAreaSelect() {
        return reserveClient.reserveAreaSelect().getData();
    }

    @Override
    public StudyRoomReserveDateClientRespDTO reserveDateList(Long venueId) {
        return reserveClient.reserveDateList(venueId).getData();
    }

    @Override
    public StudyRoomSeatMapClientRespDTO reserveV2SeatList(StudyRoomSeatQueryClientReqDTO form) {
        return reserveClient.reserveV2SeatList(form).getData();
    }

    @Override
    public StudyRoomReserveConfirmClientRespDTO reserveV2SeatConfirm(StudyRoomReserveConfirmClientReqDTO form) {
        return reserveClient.reserveV2SeatConfirm(form).getData();
    }

    @Override
    public StudyRoomSeatMapClientRespDTO reserveSeatList(StudyRoomSeatQueryV1ClientReqDTO form) {
        return reserveClient.reserveSeatList(form).getData();
    }

    @Override
    public StudyRoomReserveConfirmClientRespDTO reserveSeatConfirm(StudyRoomReserveConfirmV1ClientReqDTO form) {
        return reserveClient.reserveSeatConfirm(form).getData();
    }

    @Override
    public StudyRoomReserveAnotherCheckClientRespDTO reserveAnotherCheck(Long userReserveId) {
        return reserveClient.reserveAnotherCheck(userReserveId).getData();
    }

    @Override
    public StudyRoomUserReserveCancelTipClientRespDTO userReserveCancelTip(Long userReserveId) {
        return reserveClient.userReserveCancelTip(userReserveId).getData();
    }

    @Override
    public Integer userReserveCancel(StudyRoomUserReserveCancelClientReqDTO form) {
        return reserveClient.userReserveCancel(form).getData();
    }

    @Override
    public StudyRoomUserReserveListClientRespDTO userReserveList() {
        return reserveClient.userReserveList().getData();
    }
}
