package cn.nicomoe.aimer.study.service.client;

import cn.nicomoe.aimer.study.model.dto.StudyRoomBindMobileClientReqDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomBindMobileClientRespDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomUpdateUserInfoClientReqDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomUserDetailClientRespDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomUserFeeClientRespDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomUserIndexClientRespDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomUserSignListClientRespDTO;

public interface StudyRoomUserService {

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
     * 绑定手机号（无需已持有 token，凭微信登录 code 与手机号授权密文换取新 token）。
     */
    StudyRoomBindMobileClientRespDTO bindMobile(StudyRoomBindMobileClientReqDTO form);

    /**
     * 签到记录列表。
     */
    StudyRoomUserSignListClientRespDTO userSignList(Long id);

    /**
     * 更早的签到记录。
     */
    StudyRoomUserSignListClientRespDTO userSignListMore();
}
