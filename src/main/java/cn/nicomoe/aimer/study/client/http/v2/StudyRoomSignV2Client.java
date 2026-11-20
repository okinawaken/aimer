package cn.nicomoe.aimer.study.client.http.v2;

import cn.nicomoe.aimer.study.client.http.StudyRoomBaseClient;
import cn.nicomoe.aimer.study.client.http.v1.StudyRoomSignClient;
import cn.nicomoe.aimer.study.constant.StudyRoomApiConstants;
import cn.nicomoe.aimer.study.model.dto.StudyRoomClientResult;
import cn.nicomoe.aimer.study.model.dto.StudyRoomIndexClientRespDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomSignOutClientReqDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomSignOutClientRespDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomSignSeatListClientRespDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomSignSeatQueryClientReqDTO;
import com.dtflys.forest.annotation.Get;
import com.dtflys.forest.annotation.JSONBody;
import com.dtflys.forest.annotation.Post;
import com.dtflys.forest.annotation.Query;
import com.dtflys.forest.annotation.Var;

/**
 * 签到域（显式用户上下文）：签到、签退，与 {@link StudyRoomSignClient} 对应的方法只是用户 ID 通过 {@code @Var} 显式传入，供定时任务等无登录上下文的线程使用。
 */
public interface StudyRoomSignV2Client extends StudyRoomBaseClient {

    /**
     * 签到首页：当前签到信息、附近门店、可选套餐
     */
    @Get(url = "/mp/study/index")
    StudyRoomClientResult<StudyRoomIndexClientRespDTO> studyIndex(@Query(value = "currentLng") Double currentLng, @Query(value = "currentLat") Double currentLat, @Query(value = "venueId") Integer venueId, @Query(value = "bssid") String bssid, @Query(value = "ssid") String ssid, @Var(value = StudyRoomApiConstants.Variable.USER_ID) Long userId);

    /**
     * 签到选座。该接口有两种响应：普通用户返回座位图（{@code code=200}），存在待签到预约的用户由上游直接完成签到，返回 {@code code=SV0001} + 「预约座位XXX签到成功！」文案（{@code data=1}），两种形态由 {@link StudyRoomSignSeatListClientRespDTO} 统一承接。
     */
    @Post(url = "/mp/study/seat/list")
    StudyRoomClientResult<StudyRoomSignSeatListClientRespDTO> studySeatList(@JSONBody StudyRoomSignSeatQueryClientReqDTO form, @Var(value = StudyRoomApiConstants.Variable.USER_ID) Long userId);

    /**
     * 签退（扫码签退），返回结算结果
     */
    @Post(url = "/mp/study/signOut")
    StudyRoomClientResult<StudyRoomSignOutClientRespDTO> studySignOut(@JSONBody StudyRoomSignOutClientReqDTO form, @Var(value = StudyRoomApiConstants.Variable.USER_ID) Long userId);

}
