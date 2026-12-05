package cn.nicomoe.aimer.study.service.packagecatalog.impl;

import cn.nicomoe.aimer.study.enums.StudyRoomPackageTypeEnum;
import cn.nicomoe.aimer.study.model.dto.StudyRoomPackageCatalogInfoDTO;
import cn.nicomoe.aimer.study.service.packagecatalog.StudyRoomPackageCatalogRecommendService;
import cn.nicomoe.aimer.util.CheckUtils;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * 套餐推荐信息计算服务实现：按套餐类型换算每小时价格。
 */
@Service
public class StudyRoomPackageCatalogRecommendServiceImpl implements StudyRoomPackageCatalogRecommendService {

    @Override
    public BigDecimal calculatePriceHour(StudyRoomPackageCatalogInfoDTO catalogInfoDTO) {
        BigDecimal price = catalogInfoDTO.getPrice();
        BigDecimal divisor = this.resolveHourDivisor(catalogInfoDTO.getPackageType());
        return price.divide(divisor, 6, RoundingMode.HALF_UP);
    }

    /**
     * 解析套餐类型对应的换算系数：小时=1，包天=24，包月=720，季卡/半年卡/年卡按 30 天月折算，计次按 1 小时计。
     */
    private BigDecimal resolveHourDivisor(Integer packageType) {
        StudyRoomPackageTypeEnum packageTypeEnum = StudyRoomPackageTypeEnum.getByValue(packageType);
        CheckUtils.throwIfNull(packageTypeEnum, "未知的套餐类型：" + packageType);
        return switch (packageTypeEnum) {
            case HOUR, LEGACY_HOUR, COUNT -> BigDecimal.valueOf(1);
            case DAY, LEGACY_DAY -> BigDecimal.valueOf(24);
            case MONTH, LEGACY_MONTH -> BigDecimal.valueOf(720);
            case QUARTER -> BigDecimal.valueOf(2160);
            case HALF_YEAR -> BigDecimal.valueOf(4320);
            case YEAR -> BigDecimal.valueOf(8640);
        };
    }
}
