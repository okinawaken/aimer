package cn.nicomoe.aimer.business.study.controller;

import cn.hutool.core.util.StrUtil;
import cn.nicomoe.aimer.business.study.constant.StudyRoomAmapConstants;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomVenueCatalogBatchReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomVenueCatalogInfoDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomVenueCatalogMapDTO;
import cn.nicomoe.aimer.business.study.model.query.StudyRoomVenueCatalogQuery;
import cn.nicomoe.aimer.business.study.model.vo.StudyRoomVenueAmapConfigVO;
import cn.nicomoe.aimer.business.study.model.vo.StudyRoomVenueCatalogInfoVO;
import cn.nicomoe.aimer.business.study.model.vo.StudyRoomVenueCatalogMapVO;
import cn.nicomoe.aimer.business.study.service.StudyRoomVenueCatalogService;
import cn.nicomoe.aimer.model.dto.PageResultDTO;
import cn.nicomoe.aimer.model.vo.PageResultVO;
import cn.nicomoe.aimer.util.MapstructUtils;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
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
 * 自习室门店库接口：门店库分页、全量门店、地图配置、同步与批量生成
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping(value = EruptRestPath.ERUPT_API + "/business/study/venue-catalog")
public class StudyRoomVenueCatalogController {

    private final EruptUserService eruptUserService;
    private final StudyRoomVenueCatalogService venueCatalogService;

    /**
     * 分页查询门店库记录：按门店 ID 倒序，支持按门店 ID、门店名称与门店地址筛选。
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @GetMapping
    public R<PageResultVO<StudyRoomVenueCatalogInfoVO>> page(Page page, StudyRoomVenueCatalogQuery query) {
        PageResultDTO<StudyRoomVenueCatalogInfoDTO> venuePage = venueCatalogService.page(page, query);
        PageResultVO<StudyRoomVenueCatalogInfoVO> venueVO = venuePage.toVO(StudyRoomVenueCatalogInfoVO.class);
        return R.ok(venueVO);
    }

    /**
     * 查询全部门店基础信息，供前端一次性标出全部门店并按距离排序。
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @GetMapping(value = "/all")
    public R<List<StudyRoomVenueCatalogMapVO>> all() {
        List<StudyRoomVenueCatalogMapDTO> venueDTOList = venueCatalogService.listAll();
        List<StudyRoomVenueCatalogMapVO> venueVOList = MapstructUtils.convert(venueDTOList, StudyRoomVenueCatalogMapVO.class);
        return R.ok(venueVOList);
    }

    /**
     * 高德地图 JS API 配置：页面据此动态加载地图脚本并标注全部门店。
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @GetMapping(value = "/amap/config")
    public R<StudyRoomVenueAmapConfigVO> amapConfig() {
        StudyRoomVenueAmapConfigVO configVO = new StudyRoomVenueAmapConfigVO();
        configVO.setEnabled(StrUtil.isNotEmpty(StudyRoomAmapConstants.WEB_KEY));
        configVO.setWebKey(StudyRoomAmapConstants.WEB_KEY);
        configVO.setSecurityCode(StudyRoomAmapConstants.SECURITY_CODE);
        return R.ok(configVO);
    }

    /**
     * 主动同步新增门店：从库中最大门店 ID 开始向上逐个探测，同步上游新增门店。
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @PostMapping(value = "/sync")
    public R<Void> sync() {
        Long currentUid = eruptUserService.getCurrentUid();
        venueCatalogService.sync(currentUid);
        return R.ok();
    }

    /**
     * 批量生成门店记录（一次性任务）：提交后异步扫描区间内每个门店 ID 的详情并落库。
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @PostMapping(value = "/batch")
    public R<Void> batch(@Valid @RequestBody StudyRoomVenueCatalogBatchReqDTO req) {
        Long currentUid = eruptUserService.getCurrentUid();
        venueCatalogService.batch(currentUid, req);
        return R.ok();
    }
}
