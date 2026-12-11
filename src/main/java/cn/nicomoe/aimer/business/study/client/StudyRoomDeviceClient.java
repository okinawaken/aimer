package cn.nicomoe.aimer.business.study.client;

import cn.nicomoe.aimer.business.study.model.dto.StudyRoomClientResult;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomEspLightTurnClientReqDTO;
import com.dtflys.forest.annotation.JSONBody;
import com.dtflys.forest.annotation.Post;

/**
 * 设备域：座位灯控
 */
public interface StudyRoomDeviceClient extends StudyRoomBaseClient {

    /**
     * 座位灯控（开灯 / 关灯）
     */
    @Post(url = "/mp/espLight/turn")
    StudyRoomClientResult<Void> espLightTurn(@JSONBody StudyRoomEspLightTurnClientReqDTO form);

}
