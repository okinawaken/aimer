package cn.nicomoe.aimer.business.study.service.impl;

import cn.nicomoe.aimer.business.study.client.StudyRoomGuardClient;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomGuardListClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomGuardOpenClientReqDTO;
import cn.nicomoe.aimer.business.study.service.StudyRoomGuardService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class StudyRoomGuardServiceImpl implements StudyRoomGuardService {

    private final StudyRoomGuardClient guardClient;

    @Override
    public StudyRoomGuardListClientRespDTO guardSelect(Long venueId) {
        return guardClient.guardSelect(venueId).getData();
    }

    @Override
    public void guardOpen(StudyRoomGuardOpenClientReqDTO form) {
        guardClient.guardOpen(form);
    }
}
