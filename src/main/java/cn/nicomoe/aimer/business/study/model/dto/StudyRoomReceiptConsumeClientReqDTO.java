package cn.nicomoe.aimer.business.study.model.dto;

import lombok.Data;

/**
 * 美团团购券核销（/mp/receipt/consume）
 */
@Data
public class StudyRoomReceiptConsumeClientReqDTO {

    /**
     * 门店ID（必填）
     */
    private Long venueId;

    /**
     * 团购券码（必填）
     */
    private String receiptCode;
}
