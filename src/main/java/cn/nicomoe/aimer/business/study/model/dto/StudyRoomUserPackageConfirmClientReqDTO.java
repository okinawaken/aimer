package cn.nicomoe.aimer.business.study.model.dto;

import lombok.Data;

/**
 * 确认签退结算套餐（/mp/study/userPackage/confirm）
 */
@Data
public class StudyRoomUserPackageConfirmClientReqDTO {

    /**
     * 当前签到ID（必填）
     */
    private Long userSignId;

    /**
     * 选中的结算套餐ID（settlement 返回的 userPackageList[].id）（必填）
     */
    private Long userPackageId;

}
