package cn.nicomoe.aimer.business.study.service.client.impl;

import cn.nicomoe.aimer.business.study.client.StudyRoomConfigClient;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomConfigClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomNoticeClientRespDTO;
import cn.nicomoe.aimer.business.study.service.client.StudyRoomConfigClientService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class StudyRoomConfigClientServiceImpl implements StudyRoomConfigClientService {

    private final StudyRoomConfigClient configClient;

    @Override
    public StudyRoomConfigClientRespDTO sysConfig() {
        return configClient.sysConfig().getData();
    }

    @Override
    public StudyRoomNoticeClientRespDTO noticeBoard(Long venueId) {
        return configClient.noticeBoard(venueId).getData();
    }
}
