package cn.nicomoe.aimer.business.study.service.client;

import cn.nicomoe.aimer.business.study.model.dto.StudyRoomReserveCheckClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomReserveConfirmClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomReserveConfirmClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomReserveDateClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomSeatMapClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomSeatQueryClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserReserveListClientRespDTO;

/**
 * 预约域（显式用户上下文）：基于 v2 客户端，用户 ID 由调用方传入，供定时任务等无登录上下文的线程使用。
 */
public interface StudyRoomReserveV2ClientService {

    /**
     * 预约资格校验（指定用户）。
     */
    StudyRoomReserveCheckClientRespDTO reserveCheck(Long userId);

    /**
     * 可预约日期列表（指定用户）。
     */
    StudyRoomReserveDateClientRespDTO reserveDateList(Long userId, Long venueId);

    /**
     * 座位图（v2，指定用户）。
     */
    StudyRoomSeatMapClientRespDTO reserveV2SeatList(Long userId, StudyRoomSeatQueryClientReqDTO form);

    /**
     * 提交预约（v2，指定用户）。
     */
    StudyRoomReserveConfirmClientRespDTO reserveV2SeatConfirm(Long userId, StudyRoomReserveConfirmClientReqDTO form);

    /**
     * 我的预约列表（指定用户）。
     */
    StudyRoomUserReserveListClientRespDTO userReserveList(Long userId);
}
