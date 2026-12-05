package cn.nicomoe.aimer.study.service.packagecatalog;

import cn.nicomoe.aimer.study.model.dto.StudyRoomPackageCatalogInfoDTO;

import java.math.BigDecimal;

/**
 * 套餐推荐信息计算服务。
 */
public interface StudyRoomPackageCatalogRecommendService {

    /**
     * 计算套餐的每小时价格，无法换算时返回 null。
     */
    BigDecimal calculatePriceHour(StudyRoomPackageCatalogInfoDTO catalogInfoDTO);
}
