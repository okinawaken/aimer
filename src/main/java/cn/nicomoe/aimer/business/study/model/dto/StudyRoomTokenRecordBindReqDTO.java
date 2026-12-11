package cn.nicomoe.aimer.business.study.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 设为 bindMobile Token 的请求参数：选中 Token 的同时指定要绑定的小程序 appid。
 */
@Data
public class StudyRoomTokenRecordBindReqDTO {

    /**
     * 微信小程序 appid，见 {@link cn.nicomoe.aimer.business.study.enums.StudyRoomAppidEnum}，必填且必须是枚举中的有效值。
     */
    @NotBlank(message = "小程序 appid 不能为空")
    @Size(max = 64, message = "小程序 appid 长度不能超过{max}个字符")
    private String appid;
}
