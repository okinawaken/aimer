package cn.nicomoe.aimer.business.study.service;

import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyOrderClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyV2PackageConfirmClientReqDTO;

/**
 * 自习室订单域业务服务：在透传客户端的基础上记录下单确认结果。
 */
public interface StudyRoomOrderService {

    /**
     * 确认下单（v2），并记录本次下单的确认结果。
     */
    StudyRoomBuyOrderClientRespDTO buyV2PackageConfirm(Long userId, StudyRoomBuyV2PackageConfirmClientReqDTO form);
}
