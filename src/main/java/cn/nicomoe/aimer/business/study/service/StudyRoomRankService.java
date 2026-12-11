package cn.nicomoe.aimer.business.study.service;

import cn.nicomoe.aimer.business.study.model.dto.StudyRoomRankClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomRankClientRespDTO;

/**
 * 排行榜域服务：学习时长排行榜。
 */
public interface StudyRoomRankService {

    /**
     * 学习排行榜。
     */
    StudyRoomRankClientRespDTO studyRank(StudyRoomRankClientReqDTO form);
}
