package cn.nicomoe.aimer.study.service.client.impl;

import cn.nicomoe.aimer.study.client.http.v1.StudyRoomVoucherClient;
import cn.nicomoe.aimer.study.model.dto.StudyRoomConsumeResultClientRespDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomDouYinVenueSelectClientRespDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomDouYinVerifyClientReqDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomReceiptConsumeClientReqDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomVenueSelectClientRespDTO;
import cn.nicomoe.aimer.study.service.client.StudyRoomVoucherService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 团购券核销域服务实现。
 */
@Service
@RequiredArgsConstructor
public class StudyRoomVoucherServiceImpl implements StudyRoomVoucherService {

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
