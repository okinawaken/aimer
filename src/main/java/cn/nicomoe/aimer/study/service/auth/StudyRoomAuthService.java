package cn.nicomoe.aimer.study.service.auth;

import cn.nicomoe.aimer.study.model.dto.StudyRoomBindMobileClientReqDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomBindMobileClientRespDTO;

/**
 * 登录授权域服务：绑定手机号。
 */
public interface StudyRoomAuthService {

    /**
     * 绑定手机号（无需已持有 token，返回 Token 列表页预先选中的 Token 数据）。
     */
    StudyRoomBindMobileClientRespDTO bindMobile(StudyRoomBindMobileClientReqDTO form);
}
