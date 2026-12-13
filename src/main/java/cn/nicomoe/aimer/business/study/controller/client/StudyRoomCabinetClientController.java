package cn.nicomoe.aimer.business.study.controller.client;

import cn.nicomoe.aimer.business.study.model.dto.StudyRoomCabinetGridListClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomCabinetGridPriceClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomCabinetLeaseCommitClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomCabinetLeaseCommitClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomCabinetLeaseOrderListClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomCabinetLeaseOverduePayClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomCabinetUserGridListClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomCabinetVenueListClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomCabinetWifiOpenClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomWxPayParamClientRespDTO;
import cn.nicomoe.aimer.business.study.model.vo.StudyRoomCabinetGridListVO;
import cn.nicomoe.aimer.business.study.model.vo.StudyRoomCabinetGridPriceVO;
import cn.nicomoe.aimer.business.study.model.vo.StudyRoomCabinetLeaseCommitVO;
import cn.nicomoe.aimer.business.study.model.vo.StudyRoomCabinetLeaseOrderListVO;
import cn.nicomoe.aimer.business.study.model.vo.StudyRoomCabinetLeaseOverduePayVO;
import cn.nicomoe.aimer.business.study.model.vo.StudyRoomCabinetUserGridListVO;
import cn.nicomoe.aimer.business.study.model.vo.StudyRoomCabinetVenueListVO;
import cn.nicomoe.aimer.business.study.model.vo.StudyRoomWxPayParamVO;
import cn.nicomoe.aimer.business.study.service.client.StudyRoomCabinetClientService;
import cn.nicomoe.aimer.util.MapstructUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import xyz.erupt.core.annotation.EruptRouter;
import xyz.erupt.core.constant.EruptRestPath;
import xyz.erupt.core.view.R;

/**
 * 自习室储物柜域接口。
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping(value = EruptRestPath.ERUPT_API + "/business/study/cabinet")
public class StudyRoomCabinetClientController {

    private final StudyRoomCabinetClientService cabinetClientService;

    /**
     * 储物柜租赁订单（无业务参数）
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @PostMapping(value = "/lease/order/list")
    public R<StudyRoomCabinetLeaseOrderListVO> cabinetLeaseOrderList() {
        StudyRoomCabinetLeaseOrderListClientRespDTO leaseOrderListDTO = cabinetClientService.cabinetLeaseOrderList();
        StudyRoomCabinetLeaseOrderListVO leaseOrderListVO = MapstructUtils.convert(leaseOrderListDTO, StudyRoomCabinetLeaseOrderListVO.class);
        return R.ok(leaseOrderListVO);
    }

    /**
     * 储物柜租赁支付（参数走 query，leaseId 必须是整数）
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @PostMapping(value = "/lease/pay")
    public R<StudyRoomWxPayParamVO> cabinetLeasePay(@RequestParam(value = "userId") Long userId, @RequestParam(value = "leaseId") Long leaseId) {
        StudyRoomWxPayParamClientRespDTO wxPayParamDTO = cabinetClientService.cabinetLeasePay(userId, leaseId);
        StudyRoomWxPayParamVO wxPayParamVO = MapstructUtils.convert(wxPayParamDTO, StudyRoomWxPayParamVO.class);
        return R.ok(wxPayParamVO);
    }

    /**
     * 储物柜下单，返回租约 ID
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @PostMapping(value = "/lease/commit")
    public R<StudyRoomCabinetLeaseCommitVO> cabinetLeaseCommit(@RequestBody StudyRoomCabinetLeaseCommitClientReqDTO form) {
        StudyRoomCabinetLeaseCommitClientRespDTO leaseCommitDTO = cabinetClientService.cabinetLeaseCommit(form);
        StudyRoomCabinetLeaseCommitVO leaseCommitVO = MapstructUtils.convert(leaseCommitDTO, StudyRoomCabinetLeaseCommitVO.class);
        return R.ok(leaseCommitVO);
    }

    /**
     * 储物柜逾期支付（参数走 query）
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @PostMapping(value = "/lease/overdue/pay")
    public R<StudyRoomCabinetLeaseOverduePayVO> cabinetLeaseOverduePay(@RequestParam(value = "leaseId") Long leaseId, @RequestParam(value = "userCode") String userCode) {
        StudyRoomCabinetLeaseOverduePayClientRespDTO overduePayDTO = cabinetClientService.cabinetLeaseOverduePay(leaseId, userCode);
        StudyRoomCabinetLeaseOverduePayVO overduePayVO = MapstructUtils.convert(overduePayDTO, StudyRoomCabinetLeaseOverduePayVO.class);
        return R.ok(overduePayVO);
    }

    /**
     * 储物柜自动退租（按最近一次租约）
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @GetMapping(value = "/lease/auto-checkout")
    public R<Void> cabinetLeaseAutoCheckout(@RequestParam(value = "lastLeaseId") Long lastLeaseId) {
        cabinetClientService.cabinetLeaseAutoCheckout(lastLeaseId);
        return R.ok();
    }

    /**
     * 储物柜开锁（WiFi 开锁，按柜格）
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @PostMapping(value = "/wifi/open")
    public R<Void> cabinetWifiOpen(@RequestBody StudyRoomCabinetWifiOpenClientReqDTO form) {
        cabinetClientService.cabinetWifiOpen(form);
        return R.ok();
    }

    /**
     * 门店的储物柜列表
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @GetMapping(value = "/venue/list")
    public R<StudyRoomCabinetVenueListVO> cabinetVenueList(@RequestParam(value = "venueId") Long venueId) {
        StudyRoomCabinetVenueListClientRespDTO cabinetVenueListDTO = cabinetClientService.cabinetVenueList(venueId);
        StudyRoomCabinetVenueListVO cabinetVenueListVO = MapstructUtils.convert(cabinetVenueListDTO, StudyRoomCabinetVenueListVO.class);
        return R.ok(cabinetVenueListVO);
    }

    /**
     * 柜体的格口列表
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @GetMapping(value = "/grid/list")
    public R<StudyRoomCabinetGridListVO> cabinetGridList(@RequestParam(value = "cabinetId") Integer cabinetId) {
        StudyRoomCabinetGridListClientRespDTO cabinetGridListDTO = cabinetClientService.cabinetGridList(cabinetId);
        StudyRoomCabinetGridListVO cabinetGridListVO = MapstructUtils.convert(cabinetGridListDTO, StudyRoomCabinetGridListVO.class);
        return R.ok(cabinetGridListVO);
    }

    /**
     * 我当前已租的柜格列表
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @GetMapping(value = "/user/grid/list")
    public R<StudyRoomCabinetUserGridListVO> cabinetUserGridList(@RequestParam(value = "venueId") Long venueId) {
        StudyRoomCabinetUserGridListClientRespDTO userGridListDTO = cabinetClientService.cabinetUserGridList(venueId);
        StudyRoomCabinetUserGridListVO userGridListVO = MapstructUtils.convert(userGridListDTO, StudyRoomCabinetUserGridListVO.class);
        return R.ok(userGridListVO);
    }

    /**
     * 柜格定价
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @GetMapping(value = "/grid/price")
    public R<StudyRoomCabinetGridPriceVO> cabinetGridPrice(@RequestParam(value = "gridId") Integer gridId) {
        StudyRoomCabinetGridPriceClientRespDTO gridPriceDTO = cabinetClientService.cabinetGridPrice(gridId);
        StudyRoomCabinetGridPriceVO gridPriceVO = MapstructUtils.convert(gridPriceDTO, StudyRoomCabinetGridPriceVO.class);
        return R.ok(gridPriceVO);
    }
}
