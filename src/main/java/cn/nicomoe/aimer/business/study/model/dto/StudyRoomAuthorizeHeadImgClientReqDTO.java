package cn.nicomoe.aimer.business.study.model.dto;

import lombok.Data;

/**
 * 更新授权头像（/mp/user/authorize/headImg）
 */
@Data
public class StudyRoomAuthorizeHeadImgClientReqDTO {

    /**
     * 微信昵称（必填）
     */
    private String nickName;

    /**
     * 微信头像地址（必填）
     */
    private String headImg;
}
