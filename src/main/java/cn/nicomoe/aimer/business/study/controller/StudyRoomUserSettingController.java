package cn.nicomoe.aimer.business.study.controller;

import cn.nicomoe.aimer.business.study.enums.StudyRoomAppidEnum;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserConfigDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserSettingReqDTO;
import cn.nicomoe.aimer.business.study.model.vo.StudyRoomAppidOptionVO;
import cn.nicomoe.aimer.business.study.model.vo.StudyRoomUserConfigVO;
import cn.nicomoe.aimer.business.study.service.StudyRoomUserSettingService;
import cn.nicomoe.aimer.util.MapstructUtils;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import xyz.erupt.core.annotation.EruptRouter;
import xyz.erupt.core.constant.EruptRestPath;
import xyz.erupt.core.view.R;
import xyz.erupt.upms.service.EruptUserService;

import java.util.Arrays;
import java.util.List;

/**
 * 用户设置 API（小程序 token、放号时刻、自动开关），以系统用户 ID 作为资源 ID，未落库的用户读默认值。
 */
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping(value = EruptRestPath.ERUPT_API + "/business/study/user-setting")
public class StudyRoomUserSettingController {

    private final StudyRoomUserSettingService settingService;
    private final EruptUserService eruptUserService;

    /**
     * 小程序 appid 下拉选项，前端据此渲染固定列表。
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @GetMapping(value = "/appid-options")
    public R<List<StudyRoomAppidOptionVO>> appidOptions() {
        List<StudyRoomAppidOptionVO> options = Arrays.stream(StudyRoomAppidEnum.values())
                .map(appidEnum -> new StudyRoomAppidOptionVO(appidEnum.getValue(), appidEnum.getDescription()))
                .toList();
        return R.ok(options);
    }

    /**
     * 查询当前登录用户的设置，字面量 {@code /me} 优先于 {@code /{id}} 匹配。
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @GetMapping(value = "/me")
    public R<StudyRoomUserConfigVO> me() {
        Long currentUid = eruptUserService.getCurrentUid();
        StudyRoomUserConfigDTO userConfigDTO = settingService.get(currentUid);
        StudyRoomUserConfigVO userConfigVO = MapstructUtils.convert(userConfigDTO, StudyRoomUserConfigVO.class);
        return R.ok(userConfigVO);
    }

    /**
     * 修改当前登录用户的设置。
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @PutMapping(value = "/me")
    public R<Void> updateMe(@Valid @RequestBody StudyRoomUserSettingReqDTO req) {
        Long currentUid = eruptUserService.getCurrentUid();
        settingService.update(currentUid, req);
        return R.ok();
    }
}
