package cn.nicomoe.aimer.business.study.service.client.impl;

import cn.nicomoe.aimer.business.study.client.StudyRoomPackageV2Client;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyOrderClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyV2PackageConfirmClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyV2PackageDetailClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyV2PackageListClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyV2PackageListClientRespDTO;
import cn.nicomoe.aimer.business.study.service.client.StudyRoomPackageV2ClientService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 套餐域（显式用户上下文）实现：仅依赖 v2 客户端。
 */
@Service
@RequiredArgsConstructor
public class StudyRoomPackageV2ClientServiceImpl implements StudyRoomPackageV2ClientService {

    private final StudyRoomPackageV2Client packageV2Client;

    @Override
    public StudyRoomBuyV2PackageListClientRespDTO buyV2PackageList(Long userId, StudyRoomBuyV2PackageListClientReqDTO form) {
        return packageV2Client.buyV2PackageList(form, userId).getData();
    }

    @Override
    public StudyRoomBuyV2PackageDetailClientRespDTO buyV2PackageDetail(Long userId, Long packageId) {
        return packageV2Client.buyV2PackageDetail(packageId, userId).getData();
    }

    @Override
    public StudyRoomBuyOrderClientRespDTO buyV2PackageConfirm(Long userId, StudyRoomBuyV2PackageConfirmClientReqDTO form) {
        return packageV2Client.buyV2PackageConfirm(form, userId).getData();
    }
}
