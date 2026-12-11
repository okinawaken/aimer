package cn.nicomoe.aimer.business.study.controller;

import cn.nicomoe.aimer.model.dto.PageResultDTO;
import cn.nicomoe.aimer.model.vo.PageResultVO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomPackageCatalogBatchReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomPackageCatalogInfoDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomPackageCatalogStatsDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomPackageCatalogVenueDTO;
import cn.nicomoe.aimer.business.study.model.query.StudyRoomPackageCatalogQuery;
import cn.nicomoe.aimer.business.study.model.vo.StudyRoomPackageCatalogInfoVO;
import cn.nicomoe.aimer.business.study.model.vo.StudyRoomPackageCatalogStatsVO;
import cn.nicomoe.aimer.business.study.model.vo.StudyRoomPackageCatalogVenueVO;
import cn.nicomoe.aimer.business.study.service.StudyRoomPackageCatalogService;
import cn.nicomoe.aimer.util.MapstructUtils;
import jakarta.validation.Valid;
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
import xyz.erupt.core.view.Page;
import xyz.erupt.core.view.R;
import xyz.erupt.upms.service.EruptUserService;

import java.util.List;

/**
 * 自习室套餐库 API：分页查询、详情、门店与座位区域筛选项、总览统计与按套餐 ID 区间批量生成。
 */
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping(value = EruptRestPath.ERUPT_API + "/business/study/package-catalog")
public class StudyRoomPackageCatalogController {

    private final StudyRoomPackageCatalogService packageCatalogService;
    private final EruptUserService eruptUserService;

    /**
     * 分页查询套餐记录。
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @GetMapping
    public R<PageResultVO<StudyRoomPackageCatalogInfoVO>> page(Page page, StudyRoomPackageCatalogQuery query) {
        PageResultDTO<StudyRoomPackageCatalogInfoDTO> catalogPage = packageCatalogService.page(page, query);
        PageResultVO<StudyRoomPackageCatalogInfoVO> catalogVO = catalogPage.toVO(StudyRoomPackageCatalogInfoVO.class);
        return R.ok(catalogVO);
    }

    /**
     * 查询套餐记录详情。
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @GetMapping(value = "/{packageId}")
    public R<StudyRoomPackageCatalogInfoVO> get(@PathVariable(value = "packageId") Long packageId) {
        StudyRoomPackageCatalogInfoDTO catalogInfoDTO = packageCatalogService.get(packageId);
        StudyRoomPackageCatalogInfoVO catalogInfoVO = MapstructUtils.convert(catalogInfoDTO, StudyRoomPackageCatalogInfoVO.class);
        return R.ok(catalogInfoVO);
    }

    /**
     * 查询套餐库总览统计：套餐总数与套餐类型筛选项（不含各类型数量）。
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @GetMapping(value = "/stats")
    public R<StudyRoomPackageCatalogStatsVO> stats() {
        StudyRoomPackageCatalogStatsDTO statsDTO = packageCatalogService.stats();
        StudyRoomPackageCatalogStatsVO statsVO = MapstructUtils.convert(statsDTO, StudyRoomPackageCatalogStatsVO.class);
        return R.ok(statsVO);
    }

    /**
     * 主动同步新增套餐：从库中最大套餐 ID 开始向上逐个探测，同步上游新增套餐。
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @PostMapping(value = "/sync")
    public R<Void> sync() {
        Long currentUid = eruptUserService.getCurrentUid();
        packageCatalogService.syncNewPackages(currentUid);
        return R.ok();
    }

    /**
     * 批量生成套餐记录（一次性任务）：提交后异步扫描区间内每个套餐 ID 的详情并落库。
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @PostMapping(value = "/batch")
    public R<Void> batch(@Valid @RequestBody StudyRoomPackageCatalogBatchReqDTO req) {
        Long currentUid = eruptUserService.getCurrentUid();
        packageCatalogService.batchGenerate(currentUid, req);
        return R.ok();
    }

    /**
     * 查询套餐库门店与座位区域筛选项。
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @GetMapping(value = "/venue-options")
    public R<List<StudyRoomPackageCatalogVenueVO>> venueOptions() {
        List<StudyRoomPackageCatalogVenueDTO> venueDTOList = packageCatalogService.listVenueOptions();
        List<StudyRoomPackageCatalogVenueVO> venueVOList = MapstructUtils.convert(venueDTOList, StudyRoomPackageCatalogVenueVO.class);
        return R.ok(venueVOList);
    }

    /**
     * 查询套餐库可用时长筛选项（去重后的可用时长说明），筛选条件与分页查询保持一致。
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @GetMapping(value = "/duration-options")
    public R<List<String>> durationOptions(StudyRoomPackageCatalogQuery query) {
        List<String> result = packageCatalogService.listDurationOptions(query);
        return R.ok(result);
    }
}
