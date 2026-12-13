package cn.nicomoe.aimer.business.study.controller.client;

import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyPackageListClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyV2PackageDetailClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyV2PackageLabelClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyV2PackageListClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyV2PackageListClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyV2PackageOptClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserPackageListClientRespDTO;
import cn.nicomoe.aimer.business.study.model.vo.StudyRoomBuyPackageListVO;
import cn.nicomoe.aimer.business.study.model.vo.StudyRoomBuyV2PackageDetailVO;
import cn.nicomoe.aimer.business.study.model.vo.StudyRoomBuyV2PackageLabelVO;
import cn.nicomoe.aimer.business.study.model.vo.StudyRoomBuyV2PackageListVO;
import cn.nicomoe.aimer.business.study.model.vo.StudyRoomBuyV2PackageOptVO;
import cn.nicomoe.aimer.business.study.model.vo.StudyRoomUserPackageListVO;
import cn.nicomoe.aimer.business.study.service.client.StudyRoomPackageClientService;
import cn.nicomoe.aimer.util.MapstructUtils;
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
import xyz.erupt.core.view.R;

/**
 * 自习室套餐商品域接口：套餐浏览、筛选项、详情与我的套餐
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping(value = EruptRestPath.ERUPT_API + "/business/study/package")
public class StudyRoomPackageClientController {

    private final StudyRoomPackageClientService packageClientService;

    /**
     * 套餐列表（旧版，按区域分组）
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @GetMapping(value = "/list")
    public R<StudyRoomBuyPackageListVO> buyPackageList() {
        StudyRoomBuyPackageListClientRespDTO packageListDTO = packageClientService.buyPackageList();
        StudyRoomBuyPackageListVO packageListVO = MapstructUtils.convert(packageListDTO, StudyRoomBuyPackageListVO.class);
        return R.ok(packageListVO);
    }

    /**
     * 套餐列表（v2，按门店/区域/类型筛选）
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @PostMapping(value = "/v2/list")
    public R<StudyRoomBuyV2PackageListVO> buyV2PackageList(@RequestBody StudyRoomBuyV2PackageListClientReqDTO form) {
        StudyRoomBuyV2PackageListClientRespDTO packageListDTO = packageClientService.buyV2PackageList(form);
        StudyRoomBuyV2PackageListVO packageListVO = MapstructUtils.convert(packageListDTO, StudyRoomBuyV2PackageListVO.class);
        return R.ok(packageListVO);
    }

    /**
     * 套餐筛选项（门店、类型、标签）
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @GetMapping(value = "/v2/opt-list")
    public R<StudyRoomBuyV2PackageOptVO> buyV2PackageOptList(@RequestParam(name = "currentLng", required = false) Double currentLng, @RequestParam(name = "currentLat", required = false) Double currentLat) {
        StudyRoomBuyV2PackageOptClientRespDTO packageOptDTO = packageClientService.buyV2PackageOptList(currentLng, currentLat);
        StudyRoomBuyV2PackageOptVO packageOptVO = MapstructUtils.convert(packageOptDTO, StudyRoomBuyV2PackageOptVO.class);
        return R.ok(packageOptVO);
    }

    /**
     * 套餐标签 / 座位区域筛选项
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @GetMapping(value = "/v2/label/select-list")
    public R<StudyRoomBuyV2PackageLabelVO> buyV2PackageLabelList(@RequestParam(value = "venueId") Long venueId) {
        StudyRoomBuyV2PackageLabelClientRespDTO packageLabelDTO = packageClientService.buyV2PackageLabelList(venueId);
        StudyRoomBuyV2PackageLabelVO packageLabelVO = MapstructUtils.convert(packageLabelDTO, StudyRoomBuyV2PackageLabelVO.class);
        return R.ok(packageLabelVO);
    }

    /**
     * 套餐详情（v2）
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @GetMapping(value = "/v2/detail/{packageId}")
    public R<StudyRoomBuyV2PackageDetailVO> buyV2PackageDetail(@PathVariable(value = "packageId") Long packageId) {
        StudyRoomBuyV2PackageDetailClientRespDTO packageDetailDTO = packageClientService.buyV2PackageDetail(packageId);
        StudyRoomBuyV2PackageDetailVO packageDetailVO = MapstructUtils.convert(packageDetailDTO, StudyRoomBuyV2PackageDetailVO.class);
        return R.ok(packageDetailVO);
    }

    /**
     * 我的套餐
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @GetMapping(value = "/user/package/list")
    public R<StudyRoomUserPackageListVO> userPackageList() {
        StudyRoomUserPackageListClientRespDTO packageListDTO = packageClientService.userPackageList();
        StudyRoomUserPackageListVO packageListVO = MapstructUtils.convert(packageListDTO, StudyRoomUserPackageListVO.class);
        return R.ok(packageListVO);
    }
}
