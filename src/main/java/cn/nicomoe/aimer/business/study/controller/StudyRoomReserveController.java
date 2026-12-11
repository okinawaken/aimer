package cn.nicomoe.aimer.business.study.controller;

import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAreaSelectClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomReserveAnotherCheckClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomReserveCheckClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomReserveConfirmClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomReserveConfirmClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomReserveConfirmV1ClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomReserveDateClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomReserveIndexClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomSeatMapClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomSeatOptionDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomSeatQueryClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomSeatQueryV1ClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserReserveCancelClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserReserveCancelTipClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserReserveListClientRespDTO;
import cn.nicomoe.aimer.business.study.model.query.StudyRoomReserveIndexQuery;
import cn.nicomoe.aimer.business.study.model.vo.StudyRoomAreaSelectVO;
import cn.nicomoe.aimer.business.study.model.vo.StudyRoomReserveAnotherCheckVO;
import cn.nicomoe.aimer.business.study.model.vo.StudyRoomReserveCheckVO;
import cn.nicomoe.aimer.business.study.model.vo.StudyRoomReserveConfirmVO;
import cn.nicomoe.aimer.business.study.model.vo.StudyRoomReserveDateVO;
import cn.nicomoe.aimer.business.study.model.vo.StudyRoomReserveIndexVO;
import cn.nicomoe.aimer.business.study.model.vo.StudyRoomSeatMapVO;
import cn.nicomoe.aimer.business.study.model.vo.StudyRoomSeatOptionVO;
import cn.nicomoe.aimer.business.study.model.vo.StudyRoomUserReserveCancelTipVO;
import cn.nicomoe.aimer.business.study.model.vo.StudyRoomUserReserveListVO;
import cn.nicomoe.aimer.business.study.service.StudyRoomReserveService;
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

import java.util.List;

/**
 * 自习室预约域接口：预约首页、座位图、下单、我的预约、取消
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping(value = EruptRestPath.ERUPT_API + "/business/study/reserve")
public class StudyRoomReserveController {

    private final StudyRoomReserveService reserveService;

    /**
     * 预约首页（banner + 门店列表 + 区域筛选）
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @GetMapping(value = "/index")
    public R<StudyRoomReserveIndexVO> reserveIndex(StudyRoomReserveIndexQuery query) {
        StudyRoomReserveIndexClientRespDTO reserveIndexDTO = reserveService.reserveIndex(query);
        StudyRoomReserveIndexVO reserveIndexVO = MapstructUtils.convert(reserveIndexDTO, StudyRoomReserveIndexVO.class);
        return R.ok(reserveIndexVO);
    }

    /**
     * 区域列表（预约首页筛选）
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @GetMapping(value = "/area/select")
    public R<StudyRoomAreaSelectVO> reserveAreaSelect() {
        StudyRoomAreaSelectClientRespDTO areaSelectDTO = reserveService.reserveAreaSelect();
        StudyRoomAreaSelectVO areaSelectVO = MapstructUtils.convert(areaSelectDTO, StudyRoomAreaSelectVO.class);
        return R.ok(areaSelectVO);
    }

    /**
     * 预约资格校验（是否有可预约套餐）
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @GetMapping(value = "/check")
    public R<StudyRoomReserveCheckVO> reserveCheck() {
        StudyRoomReserveCheckClientRespDTO reserveCheckDTO = reserveService.reserveCheck();
        StudyRoomReserveCheckVO reserveCheckVO = MapstructUtils.convert(reserveCheckDTO, StudyRoomReserveCheckVO.class);
        return R.ok(reserveCheckVO);
    }

    /**
     * 可预约日期列表
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @GetMapping(value = "/v2/date/select")
    public R<StudyRoomReserveDateVO> reserveDateList(@RequestParam(value = "venueId") Long venueId) {
        StudyRoomReserveDateClientRespDTO reserveDateDTO = reserveService.reserveDateList(venueId);
        StudyRoomReserveDateVO reserveDateVO = MapstructUtils.convert(reserveDateDTO, StudyRoomReserveDateVO.class);
        return R.ok(reserveDateVO);
    }

    /**
     * 座位图（v2，推荐）
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @PostMapping(value = "/v2/seat/list")
    public R<StudyRoomSeatMapVO> reserveV2SeatList(@RequestBody StudyRoomSeatQueryClientReqDTO form) {
        StudyRoomSeatMapClientRespDTO seatMapDTO = reserveService.reserveV2SeatList(form);
        StudyRoomSeatMapVO seatMapVO = MapstructUtils.convert(seatMapDTO, StudyRoomSeatMapVO.class);
        return R.ok(seatMapVO);
    }

    /**
     * 门店区域 / 座位下拉选项（由今日座位图展平，供选择座位使用）
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @GetMapping(value = "/seat/options")
    public R<List<StudyRoomSeatOptionVO>> seatOptions(@RequestParam(value = "venueId") Long venueId) {
        List<StudyRoomSeatOptionDTO> seatOptionListDTO = reserveService.listSeatOptions(venueId);
        List<StudyRoomSeatOptionVO> seatOptionListVO = MapstructUtils.convert(seatOptionListDTO, StudyRoomSeatOptionVO.class);
        return R.ok(seatOptionListVO);
    }

    /**
     * 提交预约（v2，推荐）
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @PostMapping(value = "/v2/seat/confirm")
    public R<StudyRoomReserveConfirmVO> reserveV2SeatConfirm(@RequestBody StudyRoomReserveConfirmClientReqDTO form) {
        StudyRoomReserveConfirmClientRespDTO reserveConfirmDTO = reserveService.reserveV2SeatConfirm(form);
        StudyRoomReserveConfirmVO reserveConfirmVO = MapstructUtils.convert(reserveConfirmDTO, StudyRoomReserveConfirmVO.class);
        return R.ok(reserveConfirmVO);
    }

    /**
     * 座位图（v1，旧版，时间格式 {@code yyyy-MM-dd HH:mm}）
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @PostMapping(value = "/seat/list")
    public R<StudyRoomSeatMapVO> reserveSeatList(@RequestBody StudyRoomSeatQueryV1ClientReqDTO form) {
        StudyRoomSeatMapClientRespDTO seatMapDTO = reserveService.reserveSeatList(form);
        StudyRoomSeatMapVO seatMapVO = MapstructUtils.convert(seatMapDTO, StudyRoomSeatMapVO.class);
        return R.ok(seatMapVO);
    }

    /**
     * 提交预约（v1，旧版，时间格式 {@code yyyy-MM-dd HH:mm}）
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @PostMapping(value = "/seat/confirm")
    public R<StudyRoomReserveConfirmVO> reserveSeatConfirm(@RequestBody StudyRoomReserveConfirmV1ClientReqDTO form) {
        StudyRoomReserveConfirmClientRespDTO reserveConfirmDTO = reserveService.reserveSeatConfirm(form);
        StudyRoomReserveConfirmVO reserveConfirmVO = MapstructUtils.convert(reserveConfirmDTO, StudyRoomReserveConfirmVO.class);
        return R.ok(reserveConfirmVO);
    }

    /**
     * 是否还能再预约一个座位
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @GetMapping(value = "/another/check")
    public R<StudyRoomReserveAnotherCheckVO> reserveAnotherCheck(@RequestParam(value = "userReserveId") Long userReserveId) {
        StudyRoomReserveAnotherCheckClientRespDTO anotherCheckDTO = reserveService.reserveAnotherCheck(userReserveId);
        StudyRoomReserveAnotherCheckVO anotherCheckVO = MapstructUtils.convert(anotherCheckDTO, StudyRoomReserveAnotherCheckVO.class);
        return R.ok(anotherCheckVO);
    }

    /**
     * 我的预约列表（一次性返回全部，无分页），状态筛选由页面按枚举完成。
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @GetMapping(value = "/user/list")
    public R<StudyRoomUserReserveListVO> userReserveList() {
        StudyRoomUserReserveListClientRespDTO reserveListDTO = reserveService.userReserveList();
        StudyRoomUserReserveListVO reserveListVO = MapstructUtils.convert(reserveListDTO, StudyRoomUserReserveListVO.class);
        return R.ok(reserveListVO);
    }

    /**
     * 取消预约前的提示
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @GetMapping(value = "/user/cancel/tip")
    public R<StudyRoomUserReserveCancelTipVO> userReserveCancelTip(@RequestParam(value = "userReserveId") Long userReserveId) {
        StudyRoomUserReserveCancelTipClientRespDTO cancelTipDTO = reserveService.userReserveCancelTip(userReserveId);
        StudyRoomUserReserveCancelTipVO cancelTipVO = MapstructUtils.convert(cancelTipDTO, StudyRoomUserReserveCancelTipVO.class);
        return R.ok(cancelTipVO);
    }

    /**
     * 取消预约
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @PostMapping(value = "/user/cancel")
    public R<Integer> userReserveCancel(@RequestBody StudyRoomUserReserveCancelClientReqDTO form) {
        Integer result = reserveService.userReserveCancel(form);
        return R.ok(result);
    }
}
