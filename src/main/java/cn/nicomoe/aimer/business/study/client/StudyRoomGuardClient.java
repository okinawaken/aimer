package cn.nicomoe.aimer.business.study.client;

import cn.nicomoe.aimer.business.study.model.dto.StudyRoomClientResult;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomGuardListClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomGuardOpenClientReqDTO;
import com.dtflys.forest.annotation.Get;
import com.dtflys.forest.annotation.JSONBody;
import com.dtflys.forest.annotation.Post;
import com.dtflys.forest.annotation.Query;

/**
 * 门禁域：门禁区域列表、开门
 */
public interface StudyRoomGuardClient extends StudyRoomBaseClient {

    /**
     * 门店门禁区域列表
     */
    @Get(url = "/mp/guard/select")
    StudyRoomClientResult<StudyRoomGuardListClientRespDTO> guardSelect(@Query(value = "venueId") Long venueId);

    /**
     * 门禁开门（服务端校验/记录；物理开锁需客户端 BLE）
     */
    @Post(url = "/mp/guard/open")
    StudyRoomClientResult<Void> guardOpen(@JSONBody StudyRoomGuardOpenClientReqDTO form);

}
