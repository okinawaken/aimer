package cn.nicomoe.aimer.study.service.order.impl;

import cn.nicomoe.aimer.study.model.dto.StudyRoomBuyOrderClientRespDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomBuyPackageConfirmClientReqDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomBuyPayOrderClientReqDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomBuyV2PackageConfirmClientReqDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomUserOrderListClientRespDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomWxPayParamClientRespDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomWxPayQueryClientRespDTO;
import cn.nicomoe.aimer.study.service.client.StudyRoomPackageService;
import cn.nicomoe.aimer.study.service.order.StudyRoomOrderConfirmRecordService;
import cn.nicomoe.aimer.study.service.order.StudyRoomOrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 自习室订单服务实现
 */
@Service
@RequiredArgsConstructor
public class StudyRoomOrderServiceImpl implements StudyRoomOrderService {

    private final StudyRoomPackageService packageService;
    private final StudyRoomOrderConfirmRecordService orderConfirmRecordService;

    @Override
    public StudyRoomBuyOrderClientRespDTO buyPackageConfirm(StudyRoomBuyPackageConfirmClientReqDTO form) {
        return packageService.buyPackageConfirm(form);
    }

    @Override
    public StudyRoomBuyOrderClientRespDTO buyV2PackageConfirm(StudyRoomBuyV2PackageConfirmClientReqDTO form) {
        try {
            StudyRoomBuyOrderClientRespDTO buyOrderDTO = packageService.buyV2PackageConfirm(form);
            orderConfirmRecordService.recordSuccess(form, buyOrderDTO);
            return buyOrderDTO;
        } catch (Exception e) {
            orderConfirmRecordService.recordFailure(form, e.getMessage());
            throw e;
        }
    }

    @Override
    public StudyRoomWxPayParamClientRespDTO buyPackagePayOrder(StudyRoomBuyPayOrderClientReqDTO form) {
        return packageService.buyPackagePayOrder(form);
    }

    @Override
    public StudyRoomUserOrderListClientRespDTO userOrderList() {
        return packageService.userOrderList();
    }

    @Override
    public StudyRoomWxPayQueryClientRespDTO wxPayQueryStatus(Long payId) {
        return packageService.wxPayQueryStatus(payId);
    }
}
