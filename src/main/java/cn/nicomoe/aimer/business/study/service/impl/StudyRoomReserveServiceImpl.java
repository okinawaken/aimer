package cn.nicomoe.aimer.business.study.service.impl;

import cn.nicomoe.aimer.business.study.client.StudyRoomReserveClient;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAreaSelectClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomReserveAnotherCheckClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomReserveCheckClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomReserveConfirmClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomReserveConfirmClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomReserveConfirmV1ClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomReserveDateClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomReserveIndexClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomSeatAreaClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomSeatClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomSeatMapClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomSeatOptionDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomSeatQueryClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomSeatQueryV1ClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserReserveCancelClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserReserveCancelTipClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserReserveListClientRespDTO;
import cn.nicomoe.aimer.business.study.model.query.StudyRoomReserveIndexQuery;
import cn.nicomoe.aimer.business.study.service.StudyRoomReserveService;
import cn.nicomoe.aimer.util.CheckUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class StudyRoomReserveServiceImpl implements StudyRoomReserveService {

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
    public List<StudyRoomSeatOptionDTO> listSeatOptions(Long venueId) {
        StudyRoomSeatQueryClientReqDTO seatQuery = new StudyRoomSeatQueryClientReqDTO();
        seatQuery.setVenueId(venueId);
        seatQuery.setReserveDateStr(LocalDate.now());
        seatQuery.setReserveAnotherFlag(0);
        StudyRoomSeatMapClientRespDTO seatMapDTO = this.reserveV2SeatList(seatQuery);
        CheckUtils.throwIfNull(seatMapDTO, "未查询到门店座位信息");
        List<StudyRoomSeatOptionDTO> seatOptionList = new ArrayList<>();
        for (StudyRoomSeatAreaClientRespDTO seatAreaDTO : seatMapDTO.getVenueAreaList()) {
            for (StudyRoomSeatClientRespDTO seatDTO : seatAreaDTO.getVenueAreaSeatList()) {
                StudyRoomSeatOptionDTO seatOptionDTO = new StudyRoomSeatOptionDTO();
                seatOptionDTO.setAreaId(seatAreaDTO.getId());
                seatOptionDTO.setAreaName(seatAreaDTO.getAreaName());
                seatOptionDTO.setSeatId(seatDTO.getId());
                seatOptionDTO.setSeatNumber(seatDTO.getSeatNumber());
                seatOptionDTO.setSeatReserveState(seatDTO.getSeatReserveState());
                seatOptionDTO.setSeatReserveDesc(seatDTO.getSeatReserveDesc());
                seatOptionList.add(seatOptionDTO);
            }
        }
        return seatOptionList;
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
