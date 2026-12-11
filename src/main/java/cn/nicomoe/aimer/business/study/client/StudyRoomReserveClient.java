package cn.nicomoe.aimer.business.study.client;

import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAreaSelectClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomClientResult;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomReserveAnotherCheckClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomReserveCheckClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomReserveConfirmClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomReserveConfirmClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomReserveConfirmV1ClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomReserveDateClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomReserveIndexClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomSeatMapClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomSeatQueryClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomSeatQueryV1ClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserReserveCancelClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserReserveCancelTipClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserReserveListClientRespDTO;
import com.dtflys.forest.annotation.Get;
import com.dtflys.forest.annotation.JSONBody;
import com.dtflys.forest.annotation.Post;
import com.dtflys.forest.annotation.Query;

/**
 * 预约域：座位图、下单、我的预约、取消
 */
public interface StudyRoomReserveClient extends StudyRoomBaseClient {

    /**
     * 预约资格校验（是否有可预约套餐）
     */
    @Get(url = "/mp/reserve/check")
    StudyRoomClientResult<StudyRoomReserveCheckClientRespDTO> reserveCheck();

    /**
     * 预约首页（banner + 门店列表 + 区域筛选），channelBili 为渠道标识。
     */
    @Get(url = "/mp/reserve/index")
    StudyRoomClientResult<StudyRoomReserveIndexClientRespDTO> reserveIndex(@Query(value = "currentLng") Double currentLng, @Query(value = "currentLat") Double currentLat, @Query(value = "venueName") String venueName, @Query(value = "channelBili") Integer channelBili, @Query(value = "areaId") Long areaId);

    /**
     * 区域列表（预约首页筛选）
     */
    @Get(url = "/mp/reserve/area/select")
    StudyRoomClientResult<StudyRoomAreaSelectClientRespDTO> reserveAreaSelect();

    /**
     * 可预约日期列表（默认返回今天起 N 天，N 由 sysConfig.reserveMaxDays 决定）
     */
    @Get(url = "/mp/reserve/v2/date/select")
    StudyRoomClientResult<StudyRoomReserveDateClientRespDTO> reserveDateList(@Query(value = "venueId") Long venueId);

    /**
     * 座位图（v2，推荐）：按日期 + 时间段查询门店全部座位。时间段传空串表示查全天
     */
    @Post(url = "/mp/reserve/v2/seat/list")
    StudyRoomClientResult<StudyRoomSeatMapClientRespDTO> reserveV2SeatList(@JSONBody StudyRoomSeatQueryClientReqDTO form);

    /**
     * 提交预约（v2，推荐）。实测返回 {@code data.id} 即 userReserveId，取消预约必须用它
     */
    @Post(url = "/mp/reserve/v2/seat/confirm")
    StudyRoomClientResult<StudyRoomReserveConfirmClientRespDTO> reserveV2SeatConfirm(@JSONBody StudyRoomReserveConfirmClientReqDTO form);

    /**
     * 座位图（v1，旧版）。注意：v1 的时间参数格式是 {@code yyyy-MM-dd HH:mm}，不是 {@code HH:mm}
     */
    @Post(url = "/mp/reserve/seat/list")
    StudyRoomClientResult<StudyRoomSeatMapClientRespDTO> reserveSeatList(@JSONBody StudyRoomSeatQueryV1ClientReqDTO form);

    /**
     * 提交预约（v1，旧版）。注意：v1 的时间参数格式是 {@code yyyy-MM-dd HH:mm}
     */
    @Post(url = "/mp/reserve/seat/confirm")
    StudyRoomClientResult<StudyRoomReserveConfirmClientRespDTO> reserveSeatConfirm(@JSONBody StudyRoomReserveConfirmV1ClientReqDTO form);

    /**
     * 是否还能再预约一个座位
     */
    @Get(url = "/mp/reserve/another/check")
    StudyRoomClientResult<StudyRoomReserveAnotherCheckClientRespDTO> reserveAnotherCheck(@Query(value = "userReserveId") Long userReserveId);

    /**
     * 我的预约列表（一次性返回全部，无分页）
     */
    @Get(url = "/mp/user/userReserve/list")
    StudyRoomClientResult<StudyRoomUserReserveListClientRespDTO> userReserveList();

    /**
     * 取消预约前的提示（实测返回 {@code {tipDesc, userReserveId}}）
     */
    @Get(url = "/mp/user/userReserve/cancel/tip")
    StudyRoomClientResult<StudyRoomUserReserveCancelTipClientRespDTO> userReserveCancelTip(@Query(value = "userReserveId") Long userReserveId);

    /**
     * 取消预约。实测返回 {@code data=1}（整数），不是对象
     */
    @Post(url = "/mp/user/userReserve/cancel")
    StudyRoomClientResult<Integer> userReserveCancel(@JSONBody StudyRoomUserReserveCancelClientReqDTO form);

}
