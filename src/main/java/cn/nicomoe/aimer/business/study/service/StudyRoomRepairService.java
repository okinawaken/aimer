package cn.nicomoe.aimer.business.study.service;

import cn.nicomoe.aimer.business.study.model.dto.StudyRoomRepairClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomRepairListClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomRepairSubmitClientReqDTO;

public interface StudyRoomRepairService {

    /**
     * 提交报修。
     */
    void submitRepair(StudyRoomRepairSubmitClientReqDTO form);

    /**
     * 报修列表。
     */
    StudyRoomRepairListClientRespDTO repairList();

    /**
     * 报修详情。
     */
    StudyRoomRepairClientRespDTO repairDetail(Long id);
}
