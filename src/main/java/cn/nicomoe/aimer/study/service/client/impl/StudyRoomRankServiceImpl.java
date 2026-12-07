package cn.nicomoe.aimer.study.service.client.impl;

import cn.nicomoe.aimer.study.client.http.v1.StudyRoomRankClient;
import cn.nicomoe.aimer.study.model.dto.StudyRoomRankClientReqDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomRankClientRespDTO;
import cn.nicomoe.aimer.study.service.client.StudyRoomRankService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 排行榜域服务实现。
 */
@Service
@RequiredArgsConstructor
public class StudyRoomRankServiceImpl implements StudyRoomRankService {

    private final StudyRoomRankClient rankClient;

    @Override
    public StudyRoomRankClientRespDTO studyRank(StudyRoomRankClientReqDTO form) {
        return rankClient.studyRank(form).getData();
    }
}
