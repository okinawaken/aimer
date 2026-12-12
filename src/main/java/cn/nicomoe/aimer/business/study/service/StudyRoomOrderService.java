package cn.nicomoe.aimer.business.study.service;

import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyOrderClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyPackageConfirmClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyPayOrderClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyV2PackageConfirmClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserOrderListClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomWxPayParamClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomWxPayQueryClientRespDTO;

/**
 * 自习室订单服务：封装套餐下单、支付、订单查询及其确认记录。
 */
public interface StudyRoomOrderService {

    /**
     * 确认下单（旧版）。
     */
    StudyRoomBuyOrderClientRespDTO buyPackageConfirm(StudyRoomBuyPackageConfirmClientReqDTO form);

    /**
     * 确认下单（v2），并记录本次下单的确认结果。
     */
    StudyRoomBuyOrderClientRespDTO buyV2PackageConfirm(Long userId, StudyRoomBuyV2PackageConfirmClientReqDTO form);

    /**
     * 微信支付下单，返回支付参数。
     */
    StudyRoomWxPayParamClientRespDTO buyPackagePayOrder(StudyRoomBuyPayOrderClientReqDTO form);

    /**
     * 我的订单。
     */
    StudyRoomUserOrderListClientRespDTO userOrderList();

    /**
     * 微信支付状态查询。
     */
    StudyRoomWxPayQueryClientRespDTO wxPayQueryStatus(Long payId);
}
