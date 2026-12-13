package cn.nicomoe.aimer.business.study.controller.client;

import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserLeaveCancelClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserLeaveConfirmClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserLeaveEnterClientRespDTO;
import cn.nicomoe.aimer.business.study.model.vo.StudyRoomUserLeaveEnterVO;
import cn.nicomoe.aimer.business.study.service.client.StudyRoomLeaveClientService;
import cn.nicomoe.aimer.util.MapstructUtils;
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
import xyz.erupt.core.view.R;

@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping(value = EruptRestPath.ERUPT_API + "/business/study/leave")
public class StudyRoomLeaveClientController {

    private final StudyRoomLeaveClientService leaveClientService;

    /**
     * 进入请假页（校验可请假套餐）
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @GetMapping(value = "/enter")
    public R<StudyRoomUserLeaveEnterVO> userLeaveEnter(@RequestParam(value = "userPackageId") Long userPackageId) {
        StudyRoomUserLeaveEnterClientRespDTO leaveEnterDTO = leaveClientService.userLeaveEnter(userPackageId);
        StudyRoomUserLeaveEnterVO leaveEnterVO = MapstructUtils.convert(leaveEnterDTO, StudyRoomUserLeaveEnterVO.class);
        return R.ok(leaveEnterVO);
    }

    /**
     * 确认请假
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @PostMapping(value = "/confirm")
    public R<Integer> userLeaveConfirm(@RequestBody StudyRoomUserLeaveConfirmClientReqDTO form) {
        Integer result = leaveClientService.userLeaveConfirm(form);
        return R.ok(result);
    }

    /**
     * 取消请假
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @PostMapping(value = "/cancel")
    public R<Integer> userLeaveCancel(@RequestBody StudyRoomUserLeaveCancelClientReqDTO form) {
        Integer result = leaveClientService.userLeaveCancel(form);
        return R.ok(result);
    }
}
