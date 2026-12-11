package cn.nicomoe.aimer.business.study.model.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 批量生成 Token 记录的请求参数（一次性任务），区间为闭区间 {@code [startUserId, endUserId]}。
 */
@Data
public class StudyRoomTokenRecordBatchReqDTO {

    /**
     * 起始自习室用户 ID
     */
    @NotNull(message = "起始用户 ID 不能为空")
    @Min(value = 1, message = "起始用户 ID 必须大于 0")
    private Long startUserId;

    /**
     * 结束自习室用户 ID
     */
    @NotNull(message = "结束用户 ID 不能为空")
    @Min(value = 1, message = "结束用户 ID 必须大于 0")
    private Long endUserId;
}
