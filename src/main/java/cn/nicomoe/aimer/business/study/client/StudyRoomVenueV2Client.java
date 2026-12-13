package cn.nicomoe.aimer.business.study.client;

import cn.nicomoe.aimer.business.study.constant.StudyRoomApiConstants;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomClientResult;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomVenueClientRespDTO;
import com.dtflys.forest.annotation.Get;
import com.dtflys.forest.annotation.Query;
import com.dtflys.forest.annotation.Var;

/**
 * 门店域（显式用户上下文）：门店详情
 */
public interface StudyRoomVenueV2Client extends StudyRoomBaseClient {

    /**
     * 门店详情
     */
    @Get(url = "/mp/reserve/venue/detail")
    StudyRoomClientResult<StudyRoomVenueClientRespDTO> reserveVenueDetail(@Query(value = "venueId") Long venueId, @Var(value = StudyRoomApiConstants.Variable.SYS_USER_ID) Long userId);

}
