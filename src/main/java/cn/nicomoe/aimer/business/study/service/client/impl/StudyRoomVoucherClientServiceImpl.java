package cn.nicomoe.aimer.business.study.service.client.impl;

import cn.nicomoe.aimer.business.study.client.StudyRoomVoucherClient;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomConsumeResultClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomDouYinVenueSelectClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomDouYinVerifyClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomReceiptConsumeClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomVenueSelectClientRespDTO;
import cn.nicomoe.aimer.business.study.service.client.StudyRoomVoucherClientService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 团购券核销域服务实现。
 */
@Service
@RequiredArgsConstructor
public class StudyRoomVoucherClientServiceImpl implements StudyRoomVoucherClientService {

    private final StudyRoomVoucherClient voucherClient;

    @Override
    public StudyRoomConsumeResultClientRespDTO receiptConsume(StudyRoomReceiptConsumeClientReqDTO form) {
        return voucherClient.receiptConsume(form).getData();
    }

    @Override
    public StudyRoomConsumeResultClientRespDTO douYinVerify(StudyRoomDouYinVerifyClientReqDTO form) {
        return voucherClient.douYinVerify(form).getData();
    }

    @Override
    public StudyRoomVenueSelectClientRespDTO receiptVenueSelect(Double currentLng, Double currentLat) {
        return voucherClient.receiptVenueSelect(currentLng, currentLat).getData();
    }

    @Override
    public StudyRoomDouYinVenueSelectClientRespDTO douYinVenueSelect(Double currentLng, Double currentLat) {
        return voucherClient.douYinVenueSelect(currentLng, currentLat).getData();
    }
}
