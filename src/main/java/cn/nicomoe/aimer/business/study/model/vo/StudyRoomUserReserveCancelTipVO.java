package cn.nicomoe.aimer.business.study.model.vo;

import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserReserveCancelTipClientRespDTO;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

/**
 * 取消预约提示（/mp/user/userReserve/cancel/tip）
 */
@Data
@AutoMapper(target = StudyRoomUserReserveCancelTipClientRespDTO.class)
public class StudyRoomUserReserveCancelTipVO {

    /**
     * 确认弹窗文案
     */
    private String tipDesc;

    /**
     * 预约记录ID
     */
    private Long userReserveId;
}
