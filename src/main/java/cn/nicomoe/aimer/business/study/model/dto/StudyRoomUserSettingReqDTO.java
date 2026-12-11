package cn.nicomoe.aimer.business.study.model.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 用户设置写请求：小程序 appid、token 位于外层，配置项统一放在 {@link #config}。 <b>整对象覆盖</b>：未传（null）的配置项不会保留原值。
 */
@Data
public class StudyRoomUserSettingReqDTO {

    /**
     * 微信小程序 appid，见 {@link cn.nicomoe.aimer.business.study.enums.StudyRoomAppidEnum}，必填且必须是枚举中的有效值。
     */
    @NotBlank(message = "小程序 appid 不能为空")
    @Size(max = 64, message = "小程序 appid 长度不能超过{max}个字符")
    private String appid;

    /**
     * 微信小程序 token（JWT），必填
     */
    @NotBlank(message = "小程序 token 不能为空")
    @Size(max = 1024, message = "小程序 token 长度不能超过{max}个字符")
    private String token;

    /**
     * 自习室用户配置（放号时刻、自动签到 / 签退开关、Bark 地址）
     */
    @Valid
    @NotNull(message = "用户配置不能为空")
    private StudyRoomUserConfigReqDTO config;
}
