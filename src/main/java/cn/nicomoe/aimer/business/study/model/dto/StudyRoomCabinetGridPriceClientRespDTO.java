package cn.nicomoe.aimer.business.study.model.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 柜格价格（/mp/cabinetGrip/v2/grid/price）
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class StudyRoomCabinetGridPriceClientRespDTO {

    /**
     * 最早可租日期 yyyy-MM-dd
     */
    private String startDate;

    /**
     * 每日单价（元）
     */
    private BigDecimal dailyUnitPrice;

}
