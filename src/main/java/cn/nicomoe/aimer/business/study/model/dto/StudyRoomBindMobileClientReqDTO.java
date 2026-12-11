package cn.nicomoe.aimer.business.study.model.dto;

import lombok.Data;

/**
 * 手机号绑定（{@code POST /mp/user/authorize/bindMobile}）。 小程序将 {@code wx.login()} 返回的 code 与 {@code getPhoneNumber}
 * 授权回调的 detail 原样提交。
 */
@Data
public class StudyRoomBindMobileClientReqDTO {

    /**
     * {@code wx.login()} 返回的 code（未加密）
     */
    private String wechatCode;

    /**
     * {@code wx.getPhoneNumber} 授权回调的 detail，原样透传给上游
     */
    private WechatData wechatData;

    /**
     * 微信手机号授权回调数据。
     */
    @Data
    public static class WechatData {

        /**
         * 微信加密的手机号数据（微信平台产出，非本地加密）
         */
        private String encryptedData;

        /**
         * AES 加密向量
         */
        private String iv;

        /**
         * 手机号获取凭证（新版 {@code getPhoneNumber} 返回，与 {@code encryptedData} 二选一）
         */
        private String code;

        /**
         * 云开发 cloudID，可选
         */
        private String cloudID;

        /**
         * 回调提示信息，如 {@code getPhoneNumber:ok}
         */
        private String errMsg;
    }
}
