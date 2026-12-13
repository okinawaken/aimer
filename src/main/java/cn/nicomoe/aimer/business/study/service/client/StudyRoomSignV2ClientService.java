package cn.nicomoe.aimer.business.study.service.client;

import cn.nicomoe.aimer.business.study.model.dto.StudyRoomIndexClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomIndexClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomSignOutClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomSignOutClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomSignSeatListClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomSignSeatQueryClientReqDTO;

/**
 * 签到域（显式用户上下文）：基于 v2 客户端，用户 ID 由调用方传入，供定时任务等无登录上下文的线程使用。
 */
public interface StudyRoomSignV2ClientService {

    /**
     * 签到首页（指定用户）。
     */
    StudyRoomIndexClientRespDTO studyIndex(Long userId, StudyRoomIndexClientReqDTO form);

    /**
     * 签到选座座位图（指定用户）。
     */
    StudyRoomSignSeatListClientRespDTO studySeatList(Long userId, StudyRoomSignSeatQueryClientReqDTO form);

    /**
     * 签退（指定用户）。
     */
    StudyRoomSignOutClientRespDTO studySignOut(Long userId, StudyRoomSignOutClientReqDTO form);
}
