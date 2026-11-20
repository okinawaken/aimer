package cn.nicomoe.aimer.study.controller.auth;

import cn.nicomoe.aimer.study.model.dto.StudyRoomBindMobileClientReqDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomBindMobileClientRespDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomClientResult;
import cn.nicomoe.aimer.study.model.vo.StudyRoomBindMobileVO;
import cn.nicomoe.aimer.study.service.client.StudyRoomUserService;
import cn.nicomoe.aimer.util.MapstructUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import xyz.erupt.core.constant.EruptRestPath;

/**
 * 自习室登录授权域接口：头像授权、绑定手机号
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping(value = EruptRestPath.ERUPT_API + "/study/auth")
public class StudyRoomAuthController {

    private final StudyRoomUserService userService;

    /**
     * 绑定手机号。该接口无需登录，凭请求体中的微信登录 code 与手机号授权密文直接换取 token。
     */
    @PostMapping(value = "/bind-mobile")
    public StudyRoomClientResult<StudyRoomBindMobileVO> bindMobile(@RequestBody StudyRoomBindMobileClientReqDTO form) {
        StudyRoomBindMobileClientRespDTO respDTO = userService.bindMobile(form);
        StudyRoomBindMobileVO vo = MapstructUtils.convert(respDTO, StudyRoomBindMobileVO.class);
        return StudyRoomClientResult.ok(vo);
    }
}
