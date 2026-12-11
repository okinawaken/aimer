package cn.nicomoe.aimer.business.study.model.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 批量生成套餐记录的请求参数（一次性任务），区间为闭区间 {@code [startPackageId, endPackageId]}。
 */
@Data
public class StudyRoomPackageCatalogBatchReqDTO {

    /**
     * 起始套餐 ID
     */
    @NotNull(message = "起始套餐 ID 不能为空")
    @Min(value = 1, message = "起始套餐 ID 必须大于 0")
    private Long startPackageId;

    /**
     * 结束套餐 ID
     */
    @NotNull(message = "结束套餐 ID 不能为空")
    @Min(value = 1, message = "结束套餐 ID 必须大于 0")
    private Long endPackageId;
}
