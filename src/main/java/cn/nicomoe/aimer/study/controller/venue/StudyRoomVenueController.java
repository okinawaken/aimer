package cn.nicomoe.aimer.study.controller.venue;

import cn.nicomoe.aimer.study.model.dto.StudyRoomVenueClientRespDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomVenueSelectClientRespDTO;
import cn.nicomoe.aimer.study.model.vo.StudyRoomVenueSelectVO;
import cn.nicomoe.aimer.study.model.vo.StudyRoomVenueVO;
import cn.nicomoe.aimer.study.service.client.StudyRoomVenueService;
import cn.nicomoe.aimer.util.MapstructUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import xyz.erupt.core.annotation.EruptRouter;
import xyz.erupt.core.constant.EruptRestPath;
import xyz.erupt.core.view.R;

/**
 * 自习室门店域接口：附近门店、预约可选门店、门店详情
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping(value = EruptRestPath.ERUPT_API + "/study/venue")
public class StudyRoomVenueController {

    private final StudyRoomVenueService venueService;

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
    public R<StudyRoomVenueVO> reserveVenueDetail(@RequestParam(value = "venueId") Integer venueId) {
        StudyRoomVenueClientRespDTO venueDTO = venueService.reserveVenueDetail(venueId);
        StudyRoomVenueVO venueVO = MapstructUtils.convert(venueDTO, StudyRoomVenueVO.class);
        return R.ok(venueVO);
    }
}
