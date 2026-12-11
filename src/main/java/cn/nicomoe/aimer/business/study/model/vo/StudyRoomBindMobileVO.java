package cn.nicomoe.aimer.business.study.model.vo;

import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBindMobileClientRespDTO;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

/**
 * 手机号绑定结果。
 */
@Data
@AutoMapper(target = StudyRoomBindMobileClientRespDTO.class)
public class StudyRoomBindMobileVO {

    /**
     * 绑定成功后重新签发的小程序 token（JWT）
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
