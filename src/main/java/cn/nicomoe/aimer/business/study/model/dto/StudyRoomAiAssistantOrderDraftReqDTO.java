package cn.nicomoe.aimer.business.study.model.dto;

import dev.langchain4j.model.output.structured.Description;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 生成订单草稿请求。
 */
@Data
public class StudyRoomAiAssistantOrderDraftReqDTO {

    /**
     * 套餐 ID
     */
    @NotNull(message = "套餐不能为空")
    @Description(value = "套餐 ID")
    private Long packageId;

    /**
     * 门店 ID
     */
    @NotNull(message = "门店不能为空")
    @Description(value = "门店 ID")
    private Long venueId;

    /**
     * 购买数量
     */
    @NotNull(message = "购买数量不能为空")
    @Min(value = 1, message = "购买数量必须大于 0")
    @Description(value = "购买数量")
    private Integer purchaseNum;
}
