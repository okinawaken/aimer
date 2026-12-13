package cn.nicomoe.aimer.business.study.controller.client;

import cn.nicomoe.aimer.business.study.model.dto.StudyRoomRankClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomRankClientRespDTO;
import cn.nicomoe.aimer.business.study.model.vo.StudyRoomRankVO;
import cn.nicomoe.aimer.business.study.service.client.StudyRoomRankClientService;
import cn.nicomoe.aimer.util.MapstructUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import xyz.erupt.core.annotation.EruptRouter;
import xyz.erupt.core.constant.EruptRestPath;
import xyz.erupt.core.view.R;

/**
 * 自习室排行榜域接口：学习时长排行榜
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping(value = EruptRestPath.ERUPT_API + "/business/study/rank")
public class StudyRoomRankClientController {

    private final StudyRoomRankClientService rankClientService;

    /**
     * 学习排行榜
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @PostMapping(value = "/index")
    public R<StudyRoomRankVO> studyRank(@RequestBody StudyRoomRankClientReqDTO form) {
        StudyRoomRankClientRespDTO rankDTO = rankClientService.studyRank(form);
        StudyRoomRankVO rankVO = MapstructUtils.convert(rankDTO, StudyRoomRankVO.class);
        return R.ok(rankVO);
    }
}
