package cn.nicomoe.aimer.business.study.model.dto;

import lombok.Data;

/**
 * 取消请假（/mp/user/userLeave/cancelLeave）
 */
@Data
public class StudyRoomUserLeaveCancelClientReqDTO {

    /**
     * 请假记录ID（必填）
     */
    private Long userLeaveId;
}
