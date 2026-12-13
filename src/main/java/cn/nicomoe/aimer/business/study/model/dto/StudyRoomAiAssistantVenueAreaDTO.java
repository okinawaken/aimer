package cn.nicomoe.aimer.business.study.model.dto;

import lombok.Data;

/**
 * 套餐可用区域（AI 卡片使用的精简结构）。
 */
@Data
public class StudyRoomAiAssistantVenueAreaDTO {

    /**
     * 区域 ID
     */
    private Long areaId;

    /**
     * 区域名称
     */
    private String areaName;
}
