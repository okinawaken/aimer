package cn.nicomoe.aimer.business.study.model.dto;

import lombok.Data;

/**
 * 签退可选结算套餐（/mp/study/settlePackage/select）
 */
@Data
public class StudyRoomSettlePackageClientReqDTO {

    /**
     * 门店ID（必填）
     */
    private Long venueId;

    /**
     * 当前签到ID
     */
    private Long userSignId;
}
