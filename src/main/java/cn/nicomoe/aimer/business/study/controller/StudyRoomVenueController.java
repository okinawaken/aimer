package cn.nicomoe.aimer.business.study.controller;

import cn.hutool.core.util.StrUtil;
import cn.nicomoe.aimer.model.dto.PageResultDTO;
import cn.nicomoe.aimer.model.vo.PageResultVO;
import cn.nicomoe.aimer.business.study.constant.StudyRoomAmapConstants;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomVenueBatchReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomVenueClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomVenueInfoDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomVenueMapDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomVenueSelectClientRespDTO;
import cn.nicomoe.aimer.business.study.model.query.StudyRoomVenueQuery;
import cn.nicomoe.aimer.business.study.model.vo.StudyRoomVenueAmapConfigVO;
import cn.nicomoe.aimer.business.study.model.vo.StudyRoomVenueInfoVO;
import cn.nicomoe.aimer.business.study.model.vo.StudyRoomVenueMapVO;
import cn.nicomoe.aimer.business.study.model.vo.StudyRoomVenueSelectVO;
import cn.nicomoe.aimer.business.study.model.vo.StudyRoomVenueVO;
import cn.nicomoe.aimer.business.study.service.StudyRoomVenueService;
import cn.nicomoe.aimer.business.study.service.StudyRoomVenueCatalogService;
import cn.nicomoe.aimer.util.MapstructUtils;
import jakarta.validation.Valid;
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
import xyz.erupt.core.view.Page;
import xyz.erupt.core.view.R;
import xyz.erupt.upms.service.EruptUserService;

import java.util.List;

/**
 * 自习室门店域接口：附近门店、预约可选门店、门店详情、门店库分页与全量门店、同步与批量生成
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping(value = EruptRestPath.ERUPT_API + "/business/study/venue")
public class StudyRoomVenueController {

    private final StudyRoomVenueService venueService;
    private final StudyRoomVenueCatalogService venueCatalogService;
    private final EruptUserService eruptUserService;

    /**
     * 按定位查询附近门店（签到首页、报修页用）
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @GetMapping(value = "/select")
    public R<StudyRoomVenueSelectVO> venueSelect(@RequestParam(value = "currentLng") Double currentLng, @RequestParam(value = "currentLat") Double currentLat) {
        StudyRoomVenueSelectClientRespDTO venueSelectDTO = venueService.venueSelect(currentLng, currentLat);
        StudyRoomVenueSelectVO venueSelectVO = MapstructUtils.convert(venueSelectDTO, StudyRoomVenueSelectVO.class);
        return R.ok(venueSelectVO);
    }

    /**
     * 预约可选门店列表（无定位参数）
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @GetMapping(value = "/reserve/select")
    public R<StudyRoomVenueSelectVO> reserveVenueSelect() {
        StudyRoomVenueSelectClientRespDTO venueSelectDTO = venueService.reserveVenueSelect();
        StudyRoomVenueSelectVO venueSelectVO = MapstructUtils.convert(venueSelectDTO, StudyRoomVenueSelectVO.class);
        return R.ok(venueSelectVO);
    }

    /**
     * 门店详情
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @GetMapping(value = "/reserve/detail")
    public R<StudyRoomVenueVO> reserveVenueDetail(@RequestParam(value = "venueId") Long venueId) {
        StudyRoomVenueClientRespDTO venueDTO = venueService.reserveVenueDetail(venueId);
        StudyRoomVenueVO venueVO = MapstructUtils.convert(venueDTO, StudyRoomVenueVO.class);
        return R.ok(venueVO);
    }

    /**
     * 分页查询门店库记录：按门店 ID 倒序，支持按门店 ID、门店名称与门店地址筛选。
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @GetMapping
    public R<PageResultVO<StudyRoomVenueInfoVO>> page(Page page, StudyRoomVenueQuery query) {
        PageResultDTO<StudyRoomVenueInfoDTO> venuePage = venueCatalogService.page(page, query);
        PageResultVO<StudyRoomVenueInfoVO> venueVO = venuePage.toVO(StudyRoomVenueInfoVO.class);
        return R.ok(venueVO);
    }

    /**
     * 查询全部门店基础信息，供前端一次性标出全部门店并按距离排序。
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @GetMapping(value = "/all")
    public R<List<StudyRoomVenueMapVO>> all() {
        List<StudyRoomVenueMapDTO> venueDTOList = venueCatalogService.listAll();
        List<StudyRoomVenueMapVO> venueVOList = MapstructUtils.convert(venueDTOList, StudyRoomVenueMapVO.class);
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
    public R<Void> batch(@Valid @RequestBody StudyRoomVenueBatchReqDTO req) {
        Long currentUid = eruptUserService.getCurrentUid();
        venueCatalogService.batch(currentUid, req);
        return R.ok();
    }
}
