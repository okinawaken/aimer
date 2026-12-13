package cn.nicomoe.aimer.business.study.service.client;

import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUpdateUserInfoClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserDetailClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserFeeClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserIndexClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserSignListClientRespDTO;

public interface StudyRoomUserClientService {

    /**
     * 用户概览。
     */
    StudyRoomUserIndexClientRespDTO userIndex();

    /**
     * 用户详情。
     */
    StudyRoomUserDetailClientRespDTO userDetail();

    /**
     * 欠费 / 当前签到状态。
     */
    StudyRoomUserFeeClientRespDTO userFee();

    /**
     * 修改资料。
     */
    Integer updateUserInfo(StudyRoomUpdateUserInfoClientReqDTO form);

    /**
     * 签到记录列表。
     */
    StudyRoomUserSignListClientRespDTO userSignList(Long id);

    /**
     * 更早的签到记录。
     */
    StudyRoomUserSignListClientRespDTO userSignListMore();
}
