package cn.nicomoe.aimer.business.study.controller;

import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBindMobileClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBindMobileClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomClientResult;
import cn.nicomoe.aimer.business.study.model.vo.StudyRoomBindMobileVO;
import cn.nicomoe.aimer.business.study.service.StudyRoomAuthService;
import cn.nicomoe.aimer.util.MapstructUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import xyz.erupt.core.annotation.EruptRouter;
import xyz.erupt.core.constant.EruptRestPath;

/**
 * 自习室登录授权域接口：头像授权、绑定手机号
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping(value = EruptRestPath.ERUPT_API + "/business/study/auth")
public class StudyRoomAuthController {

    private final StudyRoomAuthService authService;

    /**
     * 绑定手机号：返回当前账号在凭证管理页选中的小程序 Token。需要登录，避免未鉴权泄露 Token。
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @PostMapping(value = "/bind-mobile")
    public StudyRoomClientResult<StudyRoomBindMobileVO> bindMobile(@RequestBody StudyRoomBindMobileClientReqDTO form) {
        StudyRoomBindMobileClientRespDTO respDTO = authService.bindMobile(form);
        StudyRoomBindMobileVO vo = MapstructUtils.convert(respDTO, StudyRoomBindMobileVO.class);
        return StudyRoomClientResult.ok(vo);
    }
}
