package cn.nicomoe.aimer.study.service.client;

import cn.nicomoe.aimer.study.model.dto.StudyRoomRankClientReqDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomRankClientRespDTO;

/**
 * 排行榜域服务：学习时长排行榜。
 */
public interface StudyRoomRankService {

    /**
     * 学习排行榜。
     */
    StudyRoomRankClientRespDTO studyRank(StudyRoomRankClientReqDTO form);
}
