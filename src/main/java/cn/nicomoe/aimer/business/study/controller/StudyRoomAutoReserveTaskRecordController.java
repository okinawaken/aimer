package cn.nicomoe.aimer.business.study.controller;

import cn.nicomoe.aimer.model.dto.PageResultDTO;
import cn.nicomoe.aimer.model.vo.PageResultVO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAutoReserveTaskRecordInfoDTO;
import cn.nicomoe.aimer.business.study.model.query.StudyRoomAutoReserveTaskRecordQuery;
import cn.nicomoe.aimer.business.study.model.vo.StudyRoomAutoReserveTaskRecordInfoVO;
import cn.nicomoe.aimer.business.study.service.StudyRoomAutoReserveTaskRecordService;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import xyz.erupt.core.annotation.EruptRouter;
import xyz.erupt.core.constant.EruptRestPath;
import xyz.erupt.core.view.Page;
import xyz.erupt.core.view.R;
import xyz.erupt.upms.service.EruptUserService;

@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping(value = EruptRestPath.ERUPT_API + "/business/study/auto-reserve/task/record")
public class StudyRoomAutoReserveTaskRecordController {

    private final StudyRoomAutoReserveTaskRecordService recordService;
    private final EruptUserService eruptUserService;

    /**
     * 分页查询执行记录列表。
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @GetMapping
    public R<PageResultVO<StudyRoomAutoReserveTaskRecordInfoVO>> page(Page page, StudyRoomAutoReserveTaskRecordQuery query) {
        Long currentUid = eruptUserService.getCurrentUid();
        PageResultDTO<StudyRoomAutoReserveTaskRecordInfoDTO> recordPage = recordService.page(currentUid, page, query);
        PageResultVO<StudyRoomAutoReserveTaskRecordInfoVO> recordVO = recordPage.toVO(StudyRoomAutoReserveTaskRecordInfoVO.class);
        return R.ok(recordVO);
    }
}
