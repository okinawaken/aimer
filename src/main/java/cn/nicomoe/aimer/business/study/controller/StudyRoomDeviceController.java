package cn.nicomoe.aimer.business.study.controller;

import cn.nicomoe.aimer.business.study.model.dto.StudyRoomEspLightTurnClientReqDTO;
import cn.nicomoe.aimer.business.study.service.StudyRoomDeviceService;
import jakarta.validation.Valid;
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
 * 自习室设备域接口：座位灯控
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping(value = EruptRestPath.ERUPT_API + "/business/study/device")
public class StudyRoomDeviceController {

    private final StudyRoomDeviceService deviceService;

    /**
     * 座位灯控（开灯 / 关灯）
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @PostMapping(value = "/esp-light/turn")
    public R<Void> espLightTurn(@Valid @RequestBody StudyRoomEspLightTurnClientReqDTO form) {
        deviceService.espLightTurn(form);
        return R.ok();
    }
}
