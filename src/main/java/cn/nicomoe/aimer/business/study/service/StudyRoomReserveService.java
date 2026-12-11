package cn.nicomoe.aimer.business.study.service;

import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAreaSelectClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomReserveAnotherCheckClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomReserveCheckClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomReserveConfirmClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomReserveConfirmClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomReserveConfirmV1ClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomReserveDateClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomReserveIndexClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomSeatMapClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomSeatOptionDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomSeatQueryClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomSeatQueryV1ClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserReserveCancelClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserReserveCancelTipClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserReserveListClientRespDTO;
import cn.nicomoe.aimer.business.study.model.query.StudyRoomReserveIndexQuery;

import java.util.List;

public interface StudyRoomReserveService {

    /**
     * 预约资格校验。
     */
    StudyRoomReserveCheckClientRespDTO reserveCheck();

    /**
     * 预约首页。
     */
    StudyRoomReserveIndexClientRespDTO reserveIndex(StudyRoomReserveIndexQuery query);

    /**
     * 区域列表。
     */
    StudyRoomAreaSelectClientRespDTO reserveAreaSelect();

    /**
     * 可预约日期列表。
     */
    StudyRoomReserveDateClientRespDTO reserveDateList(Long venueId);

    /**
     * 座位图（v2）。
     */
    StudyRoomSeatMapClientRespDTO reserveV2SeatList(StudyRoomSeatQueryClientReqDTO form);

    /**
     * 查询指定门店的区域 / 座位下拉选项，由今日座位图展平而来。
     */
    List<StudyRoomSeatOptionDTO> listSeatOptions(Long venueId);

    /**
     * 提交预约（v2）。
     */
    StudyRoomReserveConfirmClientRespDTO reserveV2SeatConfirm(StudyRoomReserveConfirmClientReqDTO form);

    /**
     * 座位图（v1）。
     */
    StudyRoomSeatMapClientRespDTO reserveSeatList(StudyRoomSeatQueryV1ClientReqDTO form);

    /**
     * 提交预约（v1）。
     */
    StudyRoomReserveConfirmClientRespDTO reserveSeatConfirm(StudyRoomReserveConfirmV1ClientReqDTO form);

    /**
     * 是否还能再预约一个座位。
     */
    StudyRoomReserveAnotherCheckClientRespDTO reserveAnotherCheck(Long userReserveId);

    /**
     * 取消预约前的提示。
     */
    StudyRoomUserReserveCancelTipClientRespDTO userReserveCancelTip(Long userReserveId);

    /**
     * 取消预约。
     */
    Integer userReserveCancel(StudyRoomUserReserveCancelClientReqDTO form);

    /**
     * 我的预约列表，返回全部记录，由页面按状态枚举自行筛选。
     */
    StudyRoomUserReserveListClientRespDTO userReserveList();
}
