package cn.nicomoe.aimer.business.study.service.client.impl;

import cn.nicomoe.aimer.business.study.client.StudyRoomPackageClient;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyOrderClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyPackageConfirmClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyPackageListClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyPayOrderClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyV2PackageConfirmClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyV2PackageDetailClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyV2PackageLabelClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyV2PackageListClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyV2PackageListClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyV2PackageOptClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserOrderListClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserPackageListClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomWxPayParamClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomWxPayQueryClientRespDTO;
import cn.nicomoe.aimer.business.study.service.client.StudyRoomPackageClientService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class StudyRoomPackageClientServiceImpl implements StudyRoomPackageClientService {

    private final StudyRoomPackageClient packageClient;

    @Override
    public StudyRoomBuyPackageListClientRespDTO buyPackageList() {
        return packageClient.buyPackageList().getData();
    }

    @Override
    public StudyRoomBuyV2PackageListClientRespDTO buyV2PackageList(StudyRoomBuyV2PackageListClientReqDTO form) {
        return packageClient.buyV2PackageList(form).getData();
    }

    @Override
    public StudyRoomBuyV2PackageOptClientRespDTO buyV2PackageOptList(Double currentLng, Double currentLat) {
        return packageClient.buyV2PackageOptList(currentLng, currentLat).getData();
    }

    @Override
    public StudyRoomBuyV2PackageLabelClientRespDTO buyV2PackageLabelList(Long venueId) {
        return packageClient.buyV2PackageLabelList(venueId).getData();
    }

    @Override
    public StudyRoomBuyV2PackageDetailClientRespDTO buyV2PackageDetail(Long packageId) {
        return packageClient.buyV2PackageDetail(packageId).getData();
    }

    @Override
    public StudyRoomBuyOrderClientRespDTO buyPackageConfirm(StudyRoomBuyPackageConfirmClientReqDTO form) {
        return packageClient.buyPackageConfirm(form).getData();
    }

    @Override
    public StudyRoomBuyOrderClientRespDTO buyV2PackageConfirm(StudyRoomBuyV2PackageConfirmClientReqDTO form) {
        return packageClient.buyV2PackageConfirm(form).getData();
    }

    @Override
    public StudyRoomWxPayParamClientRespDTO buyPackagePayOrder(StudyRoomBuyPayOrderClientReqDTO form) {
        return packageClient.buyPackagePayOrder(form).getData();
    }

    @Override
    public StudyRoomUserOrderListClientRespDTO userOrderList() {
        return packageClient.userOrderList().getData();
    }

    @Override
    public StudyRoomUserPackageListClientRespDTO userPackageList() {
        return packageClient.userPackageList().getData();
    }

    @Override
    public StudyRoomWxPayQueryClientRespDTO wxPayQueryStatus(Long payId) {
        return packageClient.wxPayQueryStatus(payId).getData();
    }
}
