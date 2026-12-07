package cn.nicomoe.aimer.study.controller.order;

import cn.nicomoe.aimer.study.model.dto.StudyRoomBuyOrderClientRespDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomBuyPackageConfirmClientReqDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomBuyPayOrderClientReqDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomBuyV2PackageConfirmClientReqDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomUserOrderListClientRespDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomWxPayParamClientRespDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomWxPayQueryClientRespDTO;
import cn.nicomoe.aimer.study.model.vo.StudyRoomBuyOrderVO;
import cn.nicomoe.aimer.study.model.vo.StudyRoomUserOrderListVO;
import cn.nicomoe.aimer.study.model.vo.StudyRoomWxPayParamVO;
import cn.nicomoe.aimer.study.model.vo.StudyRoomWxPayQueryVO;
import cn.nicomoe.aimer.study.service.client.StudyRoomPackageService;
import cn.nicomoe.aimer.study.service.order.StudyRoomOrderConfirmRecordService;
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
 * 自习室订单域接口：套餐下单、微信支付、我的订单与支付状态查询
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping(value = EruptRestPath.ERUPT_API + "/study/order")
public class StudyRoomOrderController {

    private final StudyRoomPackageService packageService;
    private final StudyRoomOrderConfirmRecordService orderConfirmRecordService;

    /**
     * 确认下单（旧版）
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @PostMapping(value = "/confirm")
    public R<StudyRoomBuyOrderVO> buyPackageConfirm(@RequestBody StudyRoomBuyPackageConfirmClientReqDTO form) {
        StudyRoomBuyOrderClientRespDTO buyOrderDTO = packageService.buyPackageConfirm(form);
        StudyRoomBuyOrderVO buyOrderVO = MapstructUtils.convert(buyOrderDTO, StudyRoomBuyOrderVO.class);
        return R.ok(buyOrderVO);
    }

    /**
     * 确认下单（v2）
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @PostMapping(value = "/v2/confirm")
    public R<StudyRoomBuyOrderVO> buyV2PackageConfirm(@RequestBody StudyRoomBuyV2PackageConfirmClientReqDTO form) {
        try {
            StudyRoomBuyOrderClientRespDTO buyOrderDTO = packageService.buyV2PackageConfirm(form);
            orderConfirmRecordService.recordSuccess(form, buyOrderDTO);
            StudyRoomBuyOrderVO buyOrderVO = MapstructUtils.convert(buyOrderDTO, StudyRoomBuyOrderVO.class);
            return R.ok(buyOrderVO);
        } catch (Exception e) {
            orderConfirmRecordService.recordFailure(form, e.getMessage());
            throw e;
        }
    }

    /**
     * 微信支付下单（返回小程序 wx.requestPayment 所需参数）
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @PostMapping(value = "/pay-order")
    public R<StudyRoomWxPayParamVO> buyPackagePayOrder(@RequestBody StudyRoomBuyPayOrderClientReqDTO form) {
        StudyRoomWxPayParamClientRespDTO wxPayParamDTO = packageService.buyPackagePayOrder(form);
        StudyRoomWxPayParamVO wxPayParamVO = MapstructUtils.convert(wxPayParamDTO, StudyRoomWxPayParamVO.class);
        return R.ok(wxPayParamVO);
    }

    /**
     * 我的订单
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @GetMapping(value = "/user/list")
    public R<StudyRoomUserOrderListVO> userOrderList() {
        StudyRoomUserOrderListClientRespDTO orderListDTO = packageService.userOrderList();
        StudyRoomUserOrderListVO orderListVO = MapstructUtils.convert(orderListDTO, StudyRoomUserOrderListVO.class);
        return R.ok(orderListVO);
    }

    /**
     * 微信支付状态查询（按支付单 ID）
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @PostMapping(value = "/wx/query/status/{payId}")
    public R<StudyRoomWxPayQueryVO> wxPayQueryStatus(@PathVariable(value = "payId") Long payId) {
        StudyRoomWxPayQueryClientRespDTO wxPayQueryDTO = packageService.wxPayQueryStatus(payId);
        StudyRoomWxPayQueryVO wxPayQueryVO = MapstructUtils.convert(wxPayQueryDTO, StudyRoomWxPayQueryVO.class);
        return R.ok(wxPayQueryVO);
    }
}
