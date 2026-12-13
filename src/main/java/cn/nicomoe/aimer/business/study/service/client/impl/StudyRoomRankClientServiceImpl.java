package cn.nicomoe.aimer.business.study.service.client.impl;

import cn.nicomoe.aimer.business.study.client.StudyRoomRankClient;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomRankClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomRankClientRespDTO;
import cn.nicomoe.aimer.business.study.service.client.StudyRoomRankClientService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 排行榜域服务实现。
 */
@Service
@RequiredArgsConstructor
public class StudyRoomRankClientServiceImpl implements StudyRoomRankClientService {

    private final StudyRoomRankClient rankClient;

    @Override
    public StudyRoomRankClientRespDTO studyRank(StudyRoomRankClientReqDTO form) {
        return rankClient.studyRank(form).getData();
    }
}
