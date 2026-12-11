package cn.nicomoe.aimer.business.study.model.dto;

import lombok.Data;

import java.util.List;

/**
 * 提交报修（/mp/userRepair/submit）
 */
@Data
public class StudyRoomRepairSubmitClientReqDTO {

    /**
     * 门店ID（必填）
     */
    private Long venueId;

    /**
     * 问题描述（必填）
     */
    private String repairDesc;

    /**
     * 图片地址列表（先调 /mp/image/upload 上传）
     */
    private List<String> repairImgList;
}
