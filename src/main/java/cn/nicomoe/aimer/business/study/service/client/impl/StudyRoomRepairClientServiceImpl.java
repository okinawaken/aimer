package cn.nicomoe.aimer.business.study.service.client.impl;

import cn.nicomoe.aimer.business.study.client.StudyRoomRepairClient;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomRepairClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomRepairListClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomRepairSubmitClientReqDTO;
import cn.nicomoe.aimer.business.study.service.client.StudyRoomRepairClientService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class StudyRoomRepairClientServiceImpl implements StudyRoomRepairClientService {

    private final StudyRoomRepairClient repairClient;

    @Override
    public void submitRepair(StudyRoomRepairSubmitClientReqDTO form) {
        repairClient.submitRepair(form);
    }

    @Override
    public StudyRoomRepairListClientRespDTO repairList() {
        return repairClient.repairList().getData();
    }

    @Override
    public StudyRoomRepairClientRespDTO repairDetail(Long id) {
        return repairClient.repairDetail(id).getData();
    }
}
