package cn.nicomoe.aimer.business.study.constant;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/**
 * 自习室 Redis 缓存常量，按用途分为锁（{@link Lock}）与缓存（{@link Cache}）两类
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class StudyRoomCacheConstants {

    /**
     * 锁相关常量
     */
    @NoArgsConstructor(access = AccessLevel.PRIVATE)
    public static final class Lock {

        /**
         * 自动预约执行锁前缀
         */
        private static final String AUTO_RESERVE_EXECUTE_PREFIX = "study:auto_reserve:execute:lock:";

        /**
         * 自动签到执行锁前缀
         */
        private static final String AUTO_SIGN_EXECUTE_PREFIX = "study:auto_sign:execute:lock:";

        /**
         * 自动签退执行锁前缀
         */
        private static final String AUTO_SIGN_OUT_EXECUTE_PREFIX = "study:auto_sign_out:execute:lock:";

        /**
         * Token 记录生成任务锁
         */
        public static final String TOKEN_RECORD_BATCH_GENERATE = "study:token_record:batch_generate:lock";

        /**
         * AI 套餐助手确认下单锁前缀
         */
        private static final String AI_ASSISTANT_ORDER_CONFIRM_PREFIX = "study:ai-assistant:order:confirm:lock:";

        /**
         * 套餐记录生成任务锁
         */
        public static final String PACKAGE_CATALOG_BATCH_GENERATE = "study:package_catalog:batch_generate:lock";

        /**
         * 门店记录生成任务锁
         */
        public static final String VENUE_CATALOG_BATCH_GENERATE = "study:venue_catalog:batch_generate:lock";

        public static String autoReserveExecute(Long taskId) {
            return AUTO_RESERVE_EXECUTE_PREFIX + taskId;
        }

        public static String autoSignExecute(Long userId) {
            return AUTO_SIGN_EXECUTE_PREFIX + userId;
        }

        public static String autoSignOutExecute(Long userId) {
            return AUTO_SIGN_OUT_EXECUTE_PREFIX + userId;
        }

        public static String aiAssistantOrderConfirm(Long userId, String draftId) {
            return AI_ASSISTANT_ORDER_CONFIRM_PREFIX + userId + ":" + draftId;
        }

    }

    /**
     * 缓存相关常量
     */
    @NoArgsConstructor(access = AccessLevel.PRIVATE)
    public static final class Cache {

        /**
         * bindMobile 接口当前选中的 Token 数据（JSON，全局唯一）：在 Token 列表页选择时写入，bindMobile 接口读取后原样返回
         */
        public static final String BIND_MOBILE_SELECTED_TOKEN = "study:bind_mobile:selected_token";

        /**
         * AI 套餐助手订单草稿前缀
         */
        private static final String AI_ASSISTANT_ORDER_DRAFT_PREFIX = "study:ai-assistant:order:draft:";

        /**
         * AI 套餐助手确认结果前缀
         */
        private static final String AI_ASSISTANT_ORDER_RESULT_PREFIX = "study:ai-assistant:order:result:";

        public static String aiAssistantOrderDraft(Long userId, String draftId) {
            return AI_ASSISTANT_ORDER_DRAFT_PREFIX + userId + ":" + draftId;
        }

        public static String aiAssistantOrderResult(Long userId, String draftId) {
            return AI_ASSISTANT_ORDER_RESULT_PREFIX + userId + ":" + draftId;
        }

    }

}
