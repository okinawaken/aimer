package cn.nicomoe.aimer.study.service.packagecatalog.impl;

import cn.nicomoe.aimer.study.model.dto.StudyRoomPackageCatalogInfoDTO;
import cn.nicomoe.aimer.study.service.packagecatalog.StudyRoomPackageCatalogRecommendService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 套餐推荐信息计算服务实现：按上游可用时长说明换算每小时价格。
 */
@Service
public class StudyRoomPackageCatalogRecommendServiceImpl implements StudyRoomPackageCatalogRecommendService {

    @Override
    public BigDecimal calculatePriceHour(StudyRoomPackageCatalogInfoDTO catalogInfoDTO) {
        try {
            Matcher matcher = Pattern.compile("(\\d+)\\s*(小时|天|月|次)").matcher(catalogInfoDTO.getConsumeUseNumDesc());
            if (matcher.find()) {
                BigDecimal quantity = new BigDecimal(matcher.group(1));
                BigDecimal unitHours = switch (matcher.group(2)) {
                    case "次" -> null;
                    case "天" -> BigDecimal.valueOf(24);
                    case "月" -> BigDecimal.valueOf(720);
                    default -> BigDecimal.ONE;
                };
                if (Objects.nonNull(unitHours)) {
                    BigDecimal totalHours = quantity.multiply(unitHours);
                    return catalogInfoDTO.getPrice().divide(totalHours, 6, RoundingMode.HALF_UP);
                }
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }
}
