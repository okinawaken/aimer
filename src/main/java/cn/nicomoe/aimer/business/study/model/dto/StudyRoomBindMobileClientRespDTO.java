package cn.nicomoe.aimer.business.study.model.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

/**
 * 手机号绑定响应（{@code POST /mp/user/authorize/bindMobile}）。
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class StudyRoomBindMobileClientRespDTO {

    /**
     * 绑定成功后重新签发的小程序 token（JWT），属于凭据，禁止输出到日志
     */
    private String token;

    /**
     * 用户角色
     */
    private String role;

    /**
     * 真实姓名
     */
    private String trueName;

    /**
     * 手机号绑定状态：1 已绑定，0 未绑定
     */
    private Integer bindMobile;
}
