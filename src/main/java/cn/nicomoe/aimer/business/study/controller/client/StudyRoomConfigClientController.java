package cn.nicomoe.aimer.business.study.controller.client;

import cn.nicomoe.aimer.business.study.model.dto.StudyRoomConfigClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomNoticeClientRespDTO;
import cn.nicomoe.aimer.business.study.model.vo.StudyRoomConfigVO;
import cn.nicomoe.aimer.business.study.model.vo.StudyRoomNoticeVO;
import cn.nicomoe.aimer.business.study.service.client.StudyRoomConfigClientService;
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

@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping(value = EruptRestPath.ERUPT_API + "/business/study/config")
public class StudyRoomConfigClientController {

    private final StudyRoomConfigClientService configClientService;

    /**
     * 小程序全局配置（含可提前预约天数、保留时长等）
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @GetMapping(value = "/sys")
    public R<StudyRoomConfigVO> sysConfig() {
        StudyRoomConfigClientRespDTO configDTO = configClientService.sysConfig();
        StudyRoomConfigVO configVO = MapstructUtils.convert(configDTO, StudyRoomConfigVO.class);
        return R.ok(configVO);
    }

    /**
     * 公告栏
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @GetMapping(value = "/notice")
    public R<StudyRoomNoticeVO> noticeBoard(
            @RequestParam(value = "venueId") Long venueId) {
        StudyRoomNoticeClientRespDTO noticeDTO = configClientService.noticeBoard(venueId);
        StudyRoomNoticeVO noticeVO = MapstructUtils.convert(noticeDTO, StudyRoomNoticeVO.class);
        return R.ok(noticeVO);
    }
}
