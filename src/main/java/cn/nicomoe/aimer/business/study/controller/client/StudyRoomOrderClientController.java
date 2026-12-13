package cn.nicomoe.aimer.business.study.controller.client;

import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyOrderClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyPackageConfirmClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyPayOrderClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserOrderListClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomWxPayParamClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomWxPayQueryClientRespDTO;
import cn.nicomoe.aimer.business.study.model.vo.StudyRoomBuyOrderVO;
import cn.nicomoe.aimer.business.study.model.vo.StudyRoomUserOrderListVO;
import cn.nicomoe.aimer.business.study.model.vo.StudyRoomWxPayParamVO;
import cn.nicomoe.aimer.business.study.model.vo.StudyRoomWxPayQueryVO;
import cn.nicomoe.aimer.business.study.service.client.StudyRoomOrderClientService;
import cn.nicomoe.aimer.util.MapstructUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import xyz.erupt.core.annotation.EruptRouter;
import xyz.erupt.core.constant.EruptRestPath;
import xyz.erupt.core.view.R;

/**
 * 自习室订单域透传接口：套餐下单、微信支付、我的订单与支付状态查询
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping(value = EruptRestPath.ERUPT_API + "/business/study/order")
public class StudyRoomOrderClientController {

    private final StudyRoomOrderClientService orderClientService;

    /**
     * 确认下单（旧版）
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @PostMapping(value = "/confirm")
    public R<StudyRoomBuyOrderVO> buyPackageConfirm(@RequestBody StudyRoomBuyPackageConfirmClientReqDTO form) {
        StudyRoomBuyOrderClientRespDTO buyOrderDTO = orderClientService.buyPackageConfirm(form);
        StudyRoomBuyOrderVO buyOrderVO = MapstructUtils.convert(buyOrderDTO, StudyRoomBuyOrderVO.class);
        return R.ok(buyOrderVO);
    }

    /**
     * 微信支付下单（返回小程序 wx.requestPayment 所需参数）
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @PostMapping(value = "/pay-order")
    public R<StudyRoomWxPayParamVO> buyPackagePayOrder(@RequestBody StudyRoomBuyPayOrderClientReqDTO form) {
        StudyRoomWxPayParamClientRespDTO wxPayParamDTO = orderClientService.buyPackagePayOrder(form);
        StudyRoomWxPayParamVO wxPayParamVO = MapstructUtils.convert(wxPayParamDTO, StudyRoomWxPayParamVO.class);
        return R.ok(wxPayParamVO);
    }

    /**
     * 我的订单
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @GetMapping(value = "/user/list")
    public R<StudyRoomUserOrderListVO> userOrderList() {
        StudyRoomUserOrderListClientRespDTO orderListDTO = orderClientService.userOrderList();
        StudyRoomUserOrderListVO orderListVO = MapstructUtils.convert(orderListDTO, StudyRoomUserOrderListVO.class);
        return R.ok(orderListVO);
    }

    /**
     * 微信支付状态查询（按支付单 ID）
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @PostMapping(value = "/wx/query/status/{payId}")
    public R<StudyRoomWxPayQueryVO> wxPayQueryStatus(@PathVariable(value = "payId") Long payId) {
        StudyRoomWxPayQueryClientRespDTO wxPayQueryDTO = orderClientService.wxPayQueryStatus(payId);
        StudyRoomWxPayQueryVO wxPayQueryVO = MapstructUtils.convert(wxPayQueryDTO, StudyRoomWxPayQueryVO.class);
        return R.ok(wxPayQueryVO);
    }
}
