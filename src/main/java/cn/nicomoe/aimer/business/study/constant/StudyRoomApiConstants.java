package cn.nicomoe.aimer.business.study.constant;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/**
 * 自习室小程序（时不我待自习馆）接口常量
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class StudyRoomApiConstants {

    /**
     * 网关基础信息
     */
    @NoArgsConstructor(access = AccessLevel.PRIVATE)
    public static final class Gateway {

        /**
         * 小程序网关根地址（不含 /mp 前缀）
         */
        public static final String BASE_URL = "https://mini.winsalesaas.com/study-saas";
    }

    /**
     * 鉴权请求头
     */
    @NoArgsConstructor(access = AccessLevel.PRIVATE)
    public static final class Header {

        /**
         * 小程序用户 token（JWT）
         */
        public static final String HEADER_TOKEN = "token";

        /**
         * 小程序 appid
         */
        public static final String HEADER_APPID = "appid";
    }

    /**
     * 请求变量名
     */
    @NoArgsConstructor(access = AccessLevel.PRIVATE)
    public static final class Variable {

        /**
         * 系统用户 ID。由调用方通过 {@code @Var} 传入，用于在无登录上下文（如定时任务线程） 中指定 token 归属用户；未传时取当前登录用户。
         * 不能命名为 {@code userId}：Forest 会把 {@code @Query("userId")} 参数也注册为同名变量，导致拦截器误把上游用户 ID 当成本地系统用户 ID。
         */
        public static final String SYS_USER_ID = "sysUserId";
    }

    /**
     * API业务响应码
     */
    @NoArgsConstructor(access = AccessLevel.PRIVATE)
    public static final class ApiCode {

        /**
         * 业务成功码（注意：是字符串 "200"，不是数字）
         */
        public static final String SUCCESS_CODE = "200";

        /**
         * 小程序内的业务码
         */
        public static final String BUSINESS_CODE = "SV0001";
    }
}
