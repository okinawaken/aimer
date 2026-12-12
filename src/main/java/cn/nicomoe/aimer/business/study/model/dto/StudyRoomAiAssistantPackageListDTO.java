package cn.nicomoe.aimer.business.study.model.dto;

import lombok.Data;

import java.util.List;

/**
 * 套餐搜索卡片。
 */
@Data
public class StudyRoomAiAssistantPackageListDTO {

    /**
     * 卡片类型，前端据此渲染
     */
    private Integer cardType;

    /**
     * 匹配条数（截断前）
     */
    private Integer total;

    /**
     * 套餐列表
     */
    private List<StudyRoomAiAssistantPackageItemDTO> items;
}
