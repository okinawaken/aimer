package cn.nicomoe.aimer.study.client.http.v3;

import cn.nicomoe.aimer.study.client.http.StudyRoomBaseClient;
import cn.nicomoe.aimer.study.constant.StudyRoomApiConstants;
import cn.nicomoe.aimer.study.model.dto.StudyRoomClientResult;
import cn.nicomoe.aimer.study.model.dto.StudyRoomUserDetailClientRespDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomUserSignListClientRespDTO;
import com.dtflys.forest.annotation.Get;
import com.dtflys.forest.annotation.Header;
import com.dtflys.forest.annotation.Query;

/**
 * 用户域：用户详情、签到记录（显式 token 上下文）
 */
public interface StudyRoomUserV3Client extends StudyRoomBaseClient {

    /**
     * 用户详情
     */
    @Get(url = "/mp/user/detailInfo")
    StudyRoomClientResult<StudyRoomUserDetailClientRespDTO> userDetail(@Header(value = StudyRoomApiConstants.Header.HEADER_TOKEN) String token);

    /**
     * 签到记录列表（最近 N 条）。入参 {@code id} 传 0 即可，返回 {@code {list:[StudyRoomUserSignClientRespDTO]}}。
     */
    @Get(url = "/mp/user/userSign/list")
    StudyRoomClientResult<StudyRoomUserSignListClientRespDTO> userSignList(@Query(value = "id") Long id, @Header(value = StudyRoomApiConstants.Header.HEADER_TOKEN) String token);

    /**
     * 更早的签到记录（分页续拉，无入参）。部分账号 {@code userSign/list} 返回空，历史记录只能从该接口获取。
     */
    @Get(url = "/mp/user/userSign/list/more")
    StudyRoomClientResult<StudyRoomUserSignListClientRespDTO> userSignListMore(@Header(value = StudyRoomApiConstants.Header.HEADER_TOKEN) String token);

}
