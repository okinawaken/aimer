package cn.nicomoe.aimer.business.study.model.dto;

import lombok.Data;

/**
 * 我的套餐精简项（AI 工具返回）。
 */
@Data
public class StudyRoomAiAssistantUserPackageSummaryDTO {

    /**
     * 套餐名称
     */
    private String packageName;

    /**
     * 剩余次数
     */
    private Integer restNum;

    /**
     * 剩余时长
     */
    private String restTimeStr;

    /**
     * 有效期至
     */
    private String useExpiryDate;

    /**
     * 状态说明
     */
    private String showStatusDesc;
}
