package cn.nicomoe.aimer.study.client.http.v3;

import cn.nicomoe.aimer.study.client.http.StudyRoomBaseClient;
import cn.nicomoe.aimer.study.constant.StudyRoomApiConstants;
import cn.nicomoe.aimer.study.model.dto.StudyRoomClientResult;
import cn.nicomoe.aimer.study.model.dto.StudyRoomUserReserveListClientRespDTO;
import com.dtflys.forest.annotation.Get;
import com.dtflys.forest.annotation.Header;

/**
 * 预约域：我的预约（显式 token 上下文）
 */
public interface StudyRoomReserveV3Client extends StudyRoomBaseClient {

    /**
     * 我的预约列表（一次性返回全部，无分页）
     */
    @Get(url = "/mp/user/userReserve/list")
    StudyRoomClientResult<StudyRoomUserReserveListClientRespDTO> userReserveList(@Header(value = StudyRoomApiConstants.Header.HEADER_TOKEN) String token);
}
