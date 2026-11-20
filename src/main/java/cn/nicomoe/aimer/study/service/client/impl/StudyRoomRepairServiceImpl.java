package cn.nicomoe.aimer.study.service.client.impl;

import cn.nicomoe.aimer.study.client.http.v1.StudyRoomRepairClient;
import cn.nicomoe.aimer.study.model.dto.StudyRoomRepairClientRespDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomRepairListClientRespDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomRepairSubmitClientReqDTO;
import cn.nicomoe.aimer.study.service.client.StudyRoomRepairService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class StudyRoomRepairServiceImpl implements StudyRoomRepairService {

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
