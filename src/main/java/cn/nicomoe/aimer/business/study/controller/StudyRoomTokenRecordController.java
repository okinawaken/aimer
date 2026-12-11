package cn.nicomoe.aimer.business.study.controller;

import cn.nicomoe.aimer.model.dto.PageResultDTO;
import cn.nicomoe.aimer.model.vo.PageResultVO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomTokenRecordBatchReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomTokenRecordBindReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomTokenRecordInfoDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserOrderClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserPackageItemClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserReserveClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserSignClientRespDTO;
import cn.nicomoe.aimer.business.study.model.query.StudyRoomTokenRecordQuery;
import cn.nicomoe.aimer.business.study.model.vo.StudyRoomTokenRecordInfoVO;
import cn.nicomoe.aimer.business.study.model.vo.StudyRoomUserOrderVO;
import cn.nicomoe.aimer.business.study.model.vo.StudyRoomUserPackageItemVO;
import cn.nicomoe.aimer.business.study.model.vo.StudyRoomUserReserveVO;
import cn.nicomoe.aimer.business.study.model.vo.StudyRoomUserSignVO;
import cn.nicomoe.aimer.business.study.service.StudyRoomTokenRecordService;
import cn.nicomoe.aimer.util.MapstructUtils;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import xyz.erupt.core.annotation.EruptRouter;
import xyz.erupt.core.constant.EruptRestPath;
import xyz.erupt.core.view.Page;
import xyz.erupt.core.view.R;
import xyz.erupt.upms.service.EruptUserService;

import java.util.List;

/**
 * 自习室 Token 记录 API：分页查询、详情与一次性批量生成。
 */
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping(value = EruptRestPath.ERUPT_API + "/business/study/token/record")
public class StudyRoomTokenRecordController {

    private final StudyRoomTokenRecordService tokenRecordService;
    private final EruptUserService eruptUserService;

    /**
     * 分页查询 Token 记录：按 ID 倒序，{@code pageIndex} 为页码（从 1 开始），支持跳转任意页。
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @GetMapping
    public R<PageResultVO<StudyRoomTokenRecordInfoVO>> page(Page page, StudyRoomTokenRecordQuery query) {
        PageResultDTO<StudyRoomTokenRecordInfoDTO> recordPage = tokenRecordService.page(page, query);
        PageResultVO<StudyRoomTokenRecordInfoVO> recordVO = recordPage.toVO(StudyRoomTokenRecordInfoVO.class);
        return R.ok(recordVO);
    }

    /**
     * 查询 Token 记录基础信息。已购套餐与最近签到由独立接口并发拉取，避免详情接口被上游耗时拖慢。
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @GetMapping(value = "/{id}")
    public R<StudyRoomTokenRecordInfoVO> get(@PathVariable(value = "id") Long id) {
        StudyRoomTokenRecordInfoDTO recordInfoDTO = tokenRecordService.get(id);
        StudyRoomTokenRecordInfoVO recordInfoVO = MapstructUtils.convert(recordInfoDTO, StudyRoomTokenRecordInfoVO.class);
        return R.ok(recordInfoVO);
    }

    /**
     * 按前端传入的小程序 Token 查询该用户的已购套餐。
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @GetMapping(value = "/packages")
    public R<List<StudyRoomUserPackageItemVO>> packages(@RequestParam(value = "token") String token) {
        List<StudyRoomUserPackageItemClientRespDTO> packageList = tokenRecordService.listPackages(token);
        List<StudyRoomUserPackageItemVO> packageVOList = MapstructUtils.convert(packageList, StudyRoomUserPackageItemVO.class);
        return R.ok(packageVOList);
    }

    /**
     * 按前端传入的小程序 Token 查询该用户的最近签到。
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @GetMapping(value = "/signs")
    public R<List<StudyRoomUserSignVO>> signs(@RequestParam(value = "token") String token) {
        List<StudyRoomUserSignClientRespDTO> signList = tokenRecordService.listSigns(token);
        List<StudyRoomUserSignVO> signVOList = MapstructUtils.convert(signList, StudyRoomUserSignVO.class);
        return R.ok(signVOList);
    }

    /**
     * 按前端传入的小程序 Token 查询该用户的订单。
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @GetMapping(value = "/orders")
    public R<List<StudyRoomUserOrderVO>> orders(@RequestParam(value = "token") String token) {
        List<StudyRoomUserOrderClientRespDTO> orderList = tokenRecordService.listOrders(token);
        List<StudyRoomUserOrderVO> orderVOList = MapstructUtils.convert(orderList, StudyRoomUserOrderVO.class);
        return R.ok(orderVOList);
    }

    /**
     * 按前端传入的小程序 Token 查询该用户的预约。
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @GetMapping(value = "/reserves")
    public R<List<StudyRoomUserReserveVO>> reserves(@RequestParam(value = "token") String token) {
        List<StudyRoomUserReserveClientRespDTO> reserveList = tokenRecordService.listReserves(token);
        List<StudyRoomUserReserveVO> reserveVOList = MapstructUtils.convert(reserveList, StudyRoomUserReserveVO.class);
        return R.ok(reserveVOList);
    }

    /**
     * 批量生成 Token 记录（一次性任务）：提交后异步为区间内每个用户生成 Token 并保存用户数据。
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @PostMapping(value = "/batch")
    public R<Void> batch(@Valid @RequestBody StudyRoomTokenRecordBatchReqDTO req) {
        tokenRecordService.batchGenerate(req);
        return R.ok();
    }

    /**
     * 主动同步新增用户 Token 记录：从库中最大用户 ID 开始向上探测，为新用户补充记录。
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @PostMapping(value = "/sync")
    public R<Void> sync() {
        tokenRecordService.syncNewUsers();
        return R.ok();
    }

    /**
     * 选用指定 Token 作为 bindMobile 接口的返回数据，并把 appid 与 Token 一起保存到当前登录用户设置。
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @PostMapping(value = "/{id}/use-bind-mobile")
    public R<Void> applyBindMobileToken(@PathVariable(value = "id") Long id,
                                        @Valid @RequestBody StudyRoomTokenRecordBindReqDTO req) {
        Long currentUid = eruptUserService.getCurrentUid();
        tokenRecordService.applyBindMobileToken(currentUid, id, req);
        return R.ok();
    }
}
