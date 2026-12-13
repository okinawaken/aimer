package cn.nicomoe.aimer.business.study.service.impl;

import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyOrderClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyV2PackageConfirmClientReqDTO;
import cn.nicomoe.aimer.business.study.service.StudyRoomOrderConfirmRecordService;
import cn.nicomoe.aimer.business.study.service.StudyRoomOrderService;
import cn.nicomoe.aimer.business.study.service.client.StudyRoomPackageClientService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 自习室订单域业务服务实现：在透传服务的基础上记录下单确认结果。
 */
@Service
@RequiredArgsConstructor
public class StudyRoomOrderServiceImpl implements StudyRoomOrderService {

    private final StudyRoomPackageClientService packageClientService;
    private final StudyRoomOrderConfirmRecordService orderConfirmRecordService;

    @Override
    public StudyRoomBuyOrderClientRespDTO buyV2PackageConfirm(Long userId, StudyRoomBuyV2PackageConfirmClientReqDTO form) {
        try {
            StudyRoomBuyOrderClientRespDTO buyOrderDTO = packageClientService.buyV2PackageConfirm(form);
            orderConfirmRecordService.recordSuccess(userId, form, buyOrderDTO);
            return buyOrderDTO;
        } catch (Exception e) {
            orderConfirmRecordService.recordFailure(userId, form, e.getMessage());
            throw e;
        }
    }
}
