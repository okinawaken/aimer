package cn.nicomoe.aimer.business.study.controller;

import cn.nicomoe.aimer.business.study.model.dto.StudyRoomSeatAreaOptionDTO;
import cn.nicomoe.aimer.business.study.model.vo.StudyRoomSeatAreaOptionVO;
import cn.nicomoe.aimer.business.study.service.StudyRoomReserveService;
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

import java.util.List;

/**
 * 自习室预约域业务接口：在透传接口基础上提供派生数据
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping(value = EruptRestPath.ERUPT_API + "/business/study/reserve")
public class StudyRoomReserveController {

    private final StudyRoomReserveService reserveService;

    /**
     * 门店区域 / 座位下拉选项（由今日座位图按区域分组，供选择座位使用）
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @GetMapping(value = "/seat/options")
    public R<List<StudyRoomSeatAreaOptionVO>> seatOptions(@RequestParam(value = "venueId") Long venueId) {
        List<StudyRoomSeatAreaOptionDTO> areaOptionListDTO = reserveService.listSeatOptions(venueId);
        List<StudyRoomSeatAreaOptionVO> areaOptionListVO = MapstructUtils.convert(areaOptionListDTO, StudyRoomSeatAreaOptionVO.class);
        return R.ok(areaOptionListVO);
    }
}
