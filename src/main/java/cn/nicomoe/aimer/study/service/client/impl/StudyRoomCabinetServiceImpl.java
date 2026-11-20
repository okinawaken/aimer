package cn.nicomoe.aimer.study.service.client.impl;

import cn.nicomoe.aimer.study.client.http.v1.StudyRoomCabinetClient;
import cn.nicomoe.aimer.study.model.dto.StudyRoomCabinetGridListClientRespDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomCabinetGridPriceClientRespDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomCabinetLeaseCommitClientReqDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomCabinetLeaseCommitClientRespDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomCabinetLeaseOrderListClientRespDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomCabinetLeaseOverduePayClientRespDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomCabinetUserGridListClientRespDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomCabinetVenueListClientRespDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomCabinetWifiOpenClientReqDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomWxPayParamClientRespDTO;
import cn.nicomoe.aimer.study.service.client.StudyRoomCabinetService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 储物柜域服务实现。
 */
@Service
@RequiredArgsConstructor
public class StudyRoomCabinetServiceImpl implements StudyRoomCabinetService {

    private final StudyRoomCabinetClient cabinetClient;

    @Override
    public StudyRoomCabinetLeaseOrderListClientRespDTO cabinetLeaseOrderList() {
        return cabinetClient.cabinetLeaseOrderList().getData();
    }

    @Override
    public StudyRoomWxPayParamClientRespDTO cabinetLeasePay(Long leaseId, Long userId) {
        return cabinetClient.cabinetLeasePay(leaseId, userId).getData();
    }

    @Override
    public StudyRoomCabinetLeaseCommitClientRespDTO cabinetLeaseCommit(StudyRoomCabinetLeaseCommitClientReqDTO form) {
        return cabinetClient.cabinetLeaseCommit(form).getData();
    }

    @Override
    public StudyRoomCabinetLeaseOverduePayClientRespDTO cabinetLeaseOverduePay(Long leaseId, String userCode) {
        return cabinetClient.cabinetLeaseOverduePay(leaseId, userCode).getData();
    }

    @Override
    public void cabinetLeaseAutoCheckout(Long lastLeaseId) {
        cabinetClient.cabinetLeaseAutoCheckout(lastLeaseId);
    }

    @Override
    public void cabinetWifiOpen(StudyRoomCabinetWifiOpenClientReqDTO form) {
        cabinetClient.cabinetWifiOpen(form);
    }

    @Override
    public StudyRoomCabinetVenueListClientRespDTO cabinetVenueList(Integer venueId) {
        return cabinetClient.cabinetVenueList(venueId).getData();
    }

    @Override
    public StudyRoomCabinetGridListClientRespDTO cabinetGridList(Integer cabinetId) {
        return cabinetClient.cabinetGridList(cabinetId).getData();
    }

    @Override
    public StudyRoomCabinetUserGridListClientRespDTO cabinetUserGridList(Integer venueId) {
        return cabinetClient.cabinetUserGridList(venueId).getData();
    }

    @Override
    public StudyRoomCabinetGridPriceClientRespDTO cabinetGridPrice(Integer gridId) {
        return cabinetClient.cabinetGridPrice(gridId).getData();
    }
}
