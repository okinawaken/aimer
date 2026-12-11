package cn.nicomoe.aimer.business.study.model.dto;

import lombok.Data;

/**
 * 抖音券核销（/mp/douYin/certificate/prepareAndVerify）
 */
@Data
public class StudyRoomDouYinVerifyClientReqDTO {

    /**
     * 门店ID（必填）
     */
    private Long venueId;

    /**
     * 券码（必填）
     */
    private String receiptCode;
}
