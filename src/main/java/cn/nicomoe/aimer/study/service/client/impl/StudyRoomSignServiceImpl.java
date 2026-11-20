package cn.nicomoe.aimer.study.service.client.impl;

import cn.nicomoe.aimer.study.client.http.v1.StudyRoomSignClient;
import cn.nicomoe.aimer.study.model.dto.StudyRoomChangeSeatClientReqDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomChangeSeatConfirmClientReqDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomChangeSeatConfirmClientRespDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomEspLightTurnClientReqDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomIndexClientReqDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomIndexClientRespDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomRankClientReqDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomRankClientRespDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomSeatConfirmClientReqDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomSeatConfirmClientRespDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomSettlePackageClientReqDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomSettlePackageClientRespDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomSettlementClientReqDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomSettlementClientRespDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomSignAnotherCheckClientRespDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomSignOutClientReqDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomSignOutClientRespDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomSignSeatListClientRespDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomSignSeatMapClientRespDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomSignSeatQueryClientReqDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomUserPackageConfirmClientReqDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomUserPackageConfirmClientRespDTO;
import cn.nicomoe.aimer.study.service.client.StudyRoomSignService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class StudyRoomSignServiceImpl implements StudyRoomSignService {

    private final StudyRoomSignClient signClient;

    @Override
    public StudyRoomIndexClientRespDTO studyIndex(StudyRoomIndexClientReqDTO form) {
        return signClient.studyIndex(form.getCurrentLng(), form.getCurrentLat(), form.getVenueId(), form.getBssid(), form.getSsid()).getData();
    }

    @Override
    public StudyRoomSignSeatListClientRespDTO studySeatList(StudyRoomSignSeatQueryClientReqDTO form) {
        return signClient.studySeatList(form).getData();
    }

    @Override
    public StudyRoomSignSeatMapClientRespDTO studyChangeSeatList(StudyRoomChangeSeatClientReqDTO form) {
        return signClient.studyChangeSeatList(form).getData();
    }

    @Override
    public List<StudyRoomSettlePackageClientRespDTO> studySettlePackageSelect(
            StudyRoomSettlePackageClientReqDTO form) {
        return signClient.studySettlePackageSelect(form).getData();
    }

    @Override
    public StudyRoomSignAnotherCheckClientRespDTO studySignAnotherCheck(Integer venueId) {
        return signClient.studySignAnotherCheck(venueId).getData();
    }

    @Override
    public StudyRoomSignOutClientRespDTO studySignOut(StudyRoomSignOutClientReqDTO form) {
        return signClient.studySignOut(form).getData();
    }

    @Override
    public StudyRoomRankClientRespDTO studyRank(StudyRoomRankClientReqDTO form) {
        return signClient.studyRank(form).getData();
    }

    @Override
    public StudyRoomSeatConfirmClientRespDTO studySeatConfirm(StudyRoomSeatConfirmClientReqDTO form) {
        return signClient.studySeatConfirm(form).getData();
    }

    @Override
    public StudyRoomChangeSeatConfirmClientRespDTO studyChangeSeatConfirm(StudyRoomChangeSeatConfirmClientReqDTO form) {
        return signClient.studyChangeSeatConfirm(form).getData();
    }

    @Override
    public StudyRoomSettlementClientRespDTO studySettlement(StudyRoomSettlementClientReqDTO form) {
        return signClient.studySettlement(form).getData();
    }

    @Override
    public StudyRoomUserPackageConfirmClientRespDTO studyUserPackageConfirm(StudyRoomUserPackageConfirmClientReqDTO form) {
        return signClient.studyUserPackageConfirm(form).getData();
    }

    @Override
    public void espLightTurn(StudyRoomEspLightTurnClientReqDTO form) {
        signClient.espLightTurn(form);
    }
}
