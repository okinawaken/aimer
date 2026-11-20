package cn.nicomoe.aimer.study.service.client.impl;

import cn.nicomoe.aimer.study.client.http.v1.StudyRoomConfigClient;
import cn.nicomoe.aimer.study.model.dto.StudyRoomConfigClientRespDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomNoticeClientRespDTO;
import cn.nicomoe.aimer.study.service.client.StudyRoomConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class StudyRoomConfigServiceImpl implements StudyRoomConfigService {

    private final StudyRoomConfigClient configClient;

    @Override
    public StudyRoomConfigClientRespDTO sysConfig() {
        return configClient.sysConfig().getData();
    }

    @Override
    public StudyRoomNoticeClientRespDTO noticeBoard(Integer venueId) {
        return configClient.noticeBoard(venueId).getData();
    }
}
