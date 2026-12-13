package cn.nicomoe.aimer.business.study.service;

/**
 * 套餐推荐信息计算服务。
 */
public interface StudyRoomPackageCatalogRecommendService {

    /**
     * 按可用时长说明换算套餐可用总小时数（小时=1、天=24、月=720），无法换算时返回 0。
     */
    Integer calculateTotalHours(String consumeUseNumDesc);
}
