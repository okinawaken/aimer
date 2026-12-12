package cn.nicomoe.aimer.business.study.model.dto;

import lombok.Data;

import java.util.List;

/**
 * 我的套餐列表卡片。
 */
@Data
public class StudyRoomAiAssistantUserPackageListDTO {

    /**
     * 卡片类型，前端据此渲染
     */
    private Integer cardType;

    /**
     * 已购套餐列表
     */
    private List<StudyRoomAiAssistantUserPackageSummaryDTO> items;
}
