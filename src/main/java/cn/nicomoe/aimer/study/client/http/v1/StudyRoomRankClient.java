package cn.nicomoe.aimer.study.client.http.v1;

import cn.nicomoe.aimer.study.client.http.StudyRoomBaseClient;
import cn.nicomoe.aimer.study.model.dto.StudyRoomClientResult;
import cn.nicomoe.aimer.study.model.dto.StudyRoomRankClientReqDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomRankClientRespDTO;
import com.dtflys.forest.annotation.JSONBody;
import com.dtflys.forest.annotation.Post;

/**
 * 排行榜域：学习时长排行榜
 */
public interface StudyRoomRankClient extends StudyRoomBaseClient {

    /**
     * 学习排行榜
     */
    @Post(url = "/mp/study/rank/index")
    StudyRoomClientResult<StudyRoomRankClientRespDTO> studyRank(@JSONBody StudyRoomRankClientReqDTO form);

}
