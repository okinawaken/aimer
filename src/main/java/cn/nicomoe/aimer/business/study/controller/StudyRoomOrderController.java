package cn.nicomoe.aimer.business.study.controller;

import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyOrderClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyV2PackageConfirmClientReqDTO;
import cn.nicomoe.aimer.business.study.model.vo.StudyRoomBuyOrderVO;
import cn.nicomoe.aimer.business.study.service.StudyRoomOrderService;
import cn.nicomoe.aimer.util.MapstructUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import xyz.erupt.core.annotation.EruptRouter;
import xyz.erupt.core.constant.EruptRestPath;
import xyz.erupt.core.view.R;
import xyz.erupt.upms.service.EruptUserService;

/**
 * 自习室订单域业务接口：确认下单并记录确认结果
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping(value = EruptRestPath.ERUPT_API + "/business/study/order")
public class StudyRoomOrderController {

    private final StudyRoomOrderService orderService;
    private final EruptUserService eruptUserService;

    /**
     * 确认下单（v2）
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @PostMapping(value = "/v2/confirm")
    public R<StudyRoomBuyOrderVO> buyV2PackageConfirm(@RequestBody StudyRoomBuyV2PackageConfirmClientReqDTO form) {
        Long currentUid = eruptUserService.getCurrentUid();
        StudyRoomBuyOrderClientRespDTO buyOrderDTO = orderService.buyV2PackageConfirm(currentUid, form);
        StudyRoomBuyOrderVO buyOrderVO = MapstructUtils.convert(buyOrderDTO, StudyRoomBuyOrderVO.class);
        return R.ok(buyOrderVO);
    }
}
