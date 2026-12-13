package cn.nicomoe.aimer.business.study.client;

import cn.nicomoe.aimer.business.study.constant.StudyRoomApiConstants;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomClientResult;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomReserveCheckClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomReserveConfirmClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomReserveConfirmClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomReserveDateClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomSeatMapClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomSeatQueryClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserReserveListClientRespDTO;
import com.dtflys.forest.annotation.Get;
import com.dtflys.forest.annotation.JSONBody;
import com.dtflys.forest.annotation.Post;
import com.dtflys.forest.annotation.Query;
import com.dtflys.forest.annotation.Var;

/**
 * 预约域（显式用户上下文）：座位图、下单、我的预约
 */
public interface StudyRoomReserveV2Client extends StudyRoomBaseClient {

    /**
     * 预约资格校验（是否有可预约套餐）
     */
    @Get(url = "/mp/reserve/check")
    StudyRoomClientResult<StudyRoomReserveCheckClientRespDTO> reserveCheck(@Var(value = StudyRoomApiConstants.Variable.SYS_USER_ID) Long userId);

    /**
     * 可预约日期列表（默认返回今天起 N 天，N 由 sysConfig.reserveMaxDays 决定）
     */
    @Get(url = "/mp/reserve/v2/date/select")
    StudyRoomClientResult<StudyRoomReserveDateClientRespDTO> reserveDateList(@Query(value = "venueId") Long venueId, @Var(value = StudyRoomApiConstants.Variable.SYS_USER_ID) Long userId);

    /**
     * 座位图（v2，推荐）：按日期 + 时间段查询门店全部座位。时间段传空串表示查全天
     */
    @Post(url = "/mp/reserve/v2/seat/list")
    StudyRoomClientResult<StudyRoomSeatMapClientRespDTO> reserveV2SeatList(@JSONBody StudyRoomSeatQueryClientReqDTO form, @Var(value = StudyRoomApiConstants.Variable.SYS_USER_ID) Long userId);

    /**
     * 提交预约（v2，推荐）。实测返回 {@code data.id} 即 userReserveId，取消预约必须用它
     */
    @Post(url = "/mp/reserve/v2/seat/confirm")
    StudyRoomClientResult<StudyRoomReserveConfirmClientRespDTO> reserveV2SeatConfirm(@JSONBody StudyRoomReserveConfirmClientReqDTO form, @Var(value = StudyRoomApiConstants.Variable.SYS_USER_ID) Long userId);

    /**
     * 我的预约列表（一次性返回全部，无分页）
     */
    @Get(url = "/mp/user/userReserve/list")
    StudyRoomClientResult<StudyRoomUserReserveListClientRespDTO> userReserveList(@Var(value = StudyRoomApiConstants.Variable.SYS_USER_ID) Long userId);

}
