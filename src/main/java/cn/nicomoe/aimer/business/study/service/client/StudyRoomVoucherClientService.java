package cn.nicomoe.aimer.business.study.service.client;

import cn.nicomoe.aimer.business.study.model.dto.StudyRoomConsumeResultClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomDouYinVenueSelectClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomDouYinVerifyClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomReceiptConsumeClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomVenueSelectClientRespDTO;

/**
 * 团购券核销域服务：美团、抖音。
 */
public interface StudyRoomVoucherClientService {

    /**
     * 美团团购券核销。
     */
    StudyRoomConsumeResultClientRespDTO receiptConsume(StudyRoomReceiptConsumeClientReqDTO form);

    /**
     * 抖音券核销。
     */
    StudyRoomConsumeResultClientRespDTO douYinVerify(StudyRoomDouYinVerifyClientReqDTO form);

    /**
     * 收银台门店列表（美团团购核销）。
     */
    StudyRoomVenueSelectClientRespDTO receiptVenueSelect(Double currentLng, Double currentLat);

    /**
     * 抖音门店列表。
     */
    StudyRoomDouYinVenueSelectClientRespDTO douYinVenueSelect(Double currentLng, Double currentLat);
}
