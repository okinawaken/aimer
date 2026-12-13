package cn.nicomoe.aimer.business.study.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomSeatAreaClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomSeatAreaOptionDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomSeatMapClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomSeatOptionDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomSeatQueryClientReqDTO;
import cn.nicomoe.aimer.business.study.service.StudyRoomReserveService;
import cn.nicomoe.aimer.business.study.service.client.StudyRoomReserveClientService;
import cn.nicomoe.aimer.util.CheckUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * 自习室预约域业务服务实现：基于透传服务提供派生数据。
 */
@Service
@RequiredArgsConstructor
public class StudyRoomReserveServiceImpl implements StudyRoomReserveService {

    private final StudyRoomReserveClientService reserveClientService;

    @Override
    public List<StudyRoomSeatAreaOptionDTO> listSeatOptions(Long venueId) {
        StudyRoomSeatQueryClientReqDTO seatQueryClientReqDTO = new StudyRoomSeatQueryClientReqDTO();
        seatQueryClientReqDTO.setVenueId(venueId);
        seatQueryClientReqDTO.setReserveDateStr(LocalDate.now());
        seatQueryClientReqDTO.setReserveAnotherFlag(0);
        StudyRoomSeatMapClientRespDTO seatMapClientRespDTO = reserveClientService.reserveV2SeatList(seatQueryClientReqDTO);
        CheckUtils.throwIfNull(seatMapClientRespDTO, "未查询到门店座位信息");

        List<StudyRoomSeatAreaOptionDTO> seatAreaOptionDTOList = new ArrayList<>();
        for (StudyRoomSeatAreaClientRespDTO seatAreaClientRespDTO : CollUtil.emptyIfNull(seatMapClientRespDTO.getVenueAreaList())) {
            List<StudyRoomSeatOptionDTO> seatOptionList = CollUtil.emptyIfNull(seatAreaClientRespDTO.getVenueAreaSeatList()).stream()
                    .map(seatDTO -> {
                        StudyRoomSeatOptionDTO seatOptionDTO = new StudyRoomSeatOptionDTO();
                        seatOptionDTO.setSeatId(seatDTO.getId());
                        seatOptionDTO.setSeatNumber(seatDTO.getSeatNumber());
                        seatOptionDTO.setSeatReserveState(seatDTO.getSeatReserveState());
                        seatOptionDTO.setSeatReserveDesc(seatDTO.getSeatReserveDesc());
                        return seatOptionDTO;
                    })
                    .toList();

            StudyRoomSeatAreaOptionDTO areaOptionDTO = new StudyRoomSeatAreaOptionDTO();
            areaOptionDTO.setAreaId(seatAreaClientRespDTO.getId());
            areaOptionDTO.setAreaName(seatAreaClientRespDTO.getAreaName());
            areaOptionDTO.setSeatList(seatOptionList);
            seatAreaOptionDTOList.add(areaOptionDTO);
        }
        return seatAreaOptionDTOList;
    }
}
