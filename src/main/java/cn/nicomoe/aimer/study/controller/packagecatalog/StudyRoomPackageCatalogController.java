package cn.nicomoe.aimer.study.controller.packagecatalog;

import cn.nicomoe.aimer.model.dto.PageResultDTO;
import cn.nicomoe.aimer.model.vo.PageResultVO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomPackageCatalogBatchReqDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomPackageCatalogInfoDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomPackageCatalogStatsDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomPackageVenueDTO;
import cn.nicomoe.aimer.study.model.query.StudyRoomPackageCatalogQuery;
import cn.nicomoe.aimer.study.model.vo.StudyRoomPackageCatalogInfoVO;
import cn.nicomoe.aimer.study.model.vo.StudyRoomPackageCatalogStatsVO;
import cn.nicomoe.aimer.study.model.vo.StudyRoomPackageVenueVO;
import cn.nicomoe.aimer.study.service.packagecatalog.StudyRoomPackageCatalogService;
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

import java.util.List;

/**
 * 自习室套餐库 API：分页查询、详情、门店筛选项、总览统计与按套餐 ID 区间批量生成。
 */
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping(value = EruptRestPath.ERUPT_API + "/study/package-catalog")
public class StudyRoomPackageCatalogController {

    private final StudyRoomPackageCatalogService packageCatalogService;

    /**
     * 分页查询套餐记录。
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @GetMapping
    public R<PageResultVO<StudyRoomPackageCatalogInfoVO>> page(Page page, StudyRoomPackageCatalogQuery query) {
        PageResultDTO<StudyRoomPackageCatalogInfoDTO> catalogPage = packageCatalogService.page(page, query);
        return R.ok(catalogPage.toVO(StudyRoomPackageCatalogInfoVO.class));
    }

    /**
     * 查询套餐库总览统计。shelfStatus 可选：0 上架、1 下架；onSale 可选：0 在售、1 不在售；不传统计全部。
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @GetMapping(value = "/stats")
    public R<StudyRoomPackageCatalogStatsVO> stats(@RequestParam(value = "shelfStatus", required = false) Integer shelfStatus,
                                                   @RequestParam(value = "onSale", required = false) Integer onSale) {
        StudyRoomPackageCatalogStatsDTO statsDTO = packageCatalogService.stats(shelfStatus, onSale);
        StudyRoomPackageCatalogStatsVO statsVO = MapstructUtils.convert(statsDTO, StudyRoomPackageCatalogStatsVO.class);
        return R.ok(statsVO);
    }

    /**
     * 查询套餐库门店筛选项。
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @GetMapping(value = "/venues")
    public R<List<StudyRoomPackageVenueVO>> venues() {
        List<StudyRoomPackageVenueDTO> venueDTOList = packageCatalogService.listVenues();
        List<StudyRoomPackageVenueVO> venueVOList = MapstructUtils.convert(venueDTOList, StudyRoomPackageVenueVO.class);
        return R.ok(venueVOList);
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
     * 主动同步新增套餐：从库中最大套餐 ID 开始向上逐个探测，同步上游新增套餐。
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @PostMapping(value = "/sync")
    public R<Void> sync() {
        packageCatalogService.syncNewPackages();
        return R.ok();
    }

    /**
     * 批量生成套餐记录（一次性任务）：提交后异步扫描区间内每个套餐 ID 的详情并落库。
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @PostMapping(value = "/batch")
    public R<Void> batch(@Valid @RequestBody StudyRoomPackageCatalogBatchReqDTO req) {
        packageCatalogService.batchGenerate(req);
        return R.ok();
    }
}
