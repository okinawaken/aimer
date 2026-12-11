package cn.nicomoe.aimer.business.study.model.dto;

import cn.nicomoe.aimer.business.study.model.bo.StudyRoomUserConfigBO;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalTime;

/**
 * 用户配置写请求（不含 token，token 位于外层请求中）。
 */
@Data
@AutoMapper(target = StudyRoomUserConfigBO.class)
public class StudyRoomUserConfigReqDTO {

    /**
     * 放号时刻 {@code HH:mm[:ss]}
     */
    @JsonFormat(pattern = "HH:mm[:ss]")
    private LocalTime releaseTime;

    /**
     * 是否启用自动签到：0 关闭，1 开启
     */
    @Min(value = 0, message = "自动签到开关取值不合法")
    @Max(value = 1, message = "自动签到开关取值不合法")
    private Integer signInEnable;

    /**
     * 是否启用自动签退：0 关闭，1 开启
     */
    @Min(value = 0, message = "自动签退开关取值不合法")
    @Max(value = 1, message = "自动签退开关取值不合法")
    private Integer signOutEnable;

    /**
     * Bark 推送地址，形如 {@code https://api.day.app/{key}}，留空则不推送。
     */
    @Size(max = 512, message = "Bark 推送地址长度不能超过{max}个字符")
    private String barkUrl;
}
