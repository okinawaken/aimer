package cn.nicomoe.aimer.business.study.service.client.impl;

import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyOrderClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyPackageConfirmClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyPayOrderClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserOrderListClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomWxPayParamClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomWxPayQueryClientRespDTO;
import cn.nicomoe.aimer.business.study.service.client.StudyRoomOrderClientService;
import cn.nicomoe.aimer.business.study.service.client.StudyRoomPackageClientService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 订单域透传服务实现：仅依赖套餐透传服务。
 */
@Service
@RequiredArgsConstructor
public class StudyRoomOrderClientServiceImpl implements StudyRoomOrderClientService {

    private final StudyRoomPackageClientService packageClientService;

    @Override
    public StudyRoomBuyOrderClientRespDTO buyPackageConfirm(StudyRoomBuyPackageConfirmClientReqDTO form) {
        return packageClientService.buyPackageConfirm(form);
    }

    @Override
    public StudyRoomWxPayParamClientRespDTO buyPackagePayOrder(StudyRoomBuyPayOrderClientReqDTO form) {
        return packageClientService.buyPackagePayOrder(form);
    }

    @Override
    public StudyRoomUserOrderListClientRespDTO userOrderList() {
        return packageClientService.userOrderList();
    }

    @Override
    public StudyRoomWxPayQueryClientRespDTO wxPayQueryStatus(Long payId) {
        return packageClientService.wxPayQueryStatus(payId);
    }
}
