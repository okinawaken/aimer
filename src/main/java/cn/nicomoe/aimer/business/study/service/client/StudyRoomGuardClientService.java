package cn.nicomoe.aimer.business.study.service.client;

import cn.nicomoe.aimer.business.study.model.dto.StudyRoomGuardListClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomGuardOpenClientReqDTO;

public interface StudyRoomGuardClientService {

    /**
     * 门店门禁区域列表。
     */
    StudyRoomGuardListClientRespDTO guardSelect(Long venueId);

    /**
     * 门禁开门。
     */
    void guardOpen(StudyRoomGuardOpenClientReqDTO form);
}
