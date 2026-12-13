package cn.nicomoe.aimer.business.study.service.impl;

import cn.nicomoe.aimer.business.study.service.StudyRoomPackageCatalogRecommendService;
import org.springframework.stereotype.Service;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 套餐推荐信息计算服务实现：按上游可用时长说明换算总小时数。
 */
@Service
public class StudyRoomPackageCatalogRecommendServiceImpl implements StudyRoomPackageCatalogRecommendService {

    @Override
    public Integer calculateTotalHours(String consumeUseNumDesc) {
        try {
            Matcher matcher = Pattern.compile("(\\d+)\\s*(小时|天|月|次)").matcher(consumeUseNumDesc);
            if (matcher.find()) {
                int quantity = Integer.parseInt(matcher.group(1));
                return switch (matcher.group(2)) {
                    case "小时" -> quantity;
                    case "天" -> quantity * 24;
                    case "月" -> quantity * 720;
                    default -> 0;
                };
            }
            return 0;
        } catch (Exception e) {
            return 0;
        }
    }
}
