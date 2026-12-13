package cn.nicomoe.aimer.business.study.model.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 批量生成门店记录的请求参数（一次性任务），区间为闭区间 {@code [startVenueId, endVenueId]}。
 */
@Data
public class StudyRoomVenueCatalogBatchReqDTO {

    /**
     * 起始门店 ID
     */
    @NotNull(message = "起始门店 ID 不能为空")
    @Min(value = 1, message = "起始门店 ID 必须大于 0")
    private Long startVenueId;

    /**
     * 结束门店 ID
     */
    @NotNull(message = "结束门店 ID 不能为空")
    @Min(value = 1, message = "结束门店 ID 必须大于 0")
    private Long endVenueId;
}
