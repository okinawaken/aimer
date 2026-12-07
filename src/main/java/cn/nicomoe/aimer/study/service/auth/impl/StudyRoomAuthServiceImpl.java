package cn.nicomoe.aimer.study.service.auth.impl;

import cn.nicomoe.aimer.study.constant.StudyRoomCacheConstants;
import cn.nicomoe.aimer.study.model.dto.StudyRoomBindMobileClientReqDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomBindMobileClientRespDTO;
import cn.nicomoe.aimer.study.service.auth.StudyRoomAuthService;
import cn.nicomoe.aimer.util.CheckUtils;
import cn.nicomoe.aimer.util.GsonUtils;
import cn.nicomoe.aimer.util.RedisCacheUtils;
import org.springframework.stereotype.Service;

/**
 * 登录授权域服务实现。
 */
@Service
public class StudyRoomAuthServiceImpl implements StudyRoomAuthService {

    @Override
    public StudyRoomBindMobileClientRespDTO bindMobile(StudyRoomBindMobileClientReqDTO form) {
        String selectedJson = RedisCacheUtils.Strings.get(StudyRoomCacheConstants.Cache.BIND_MOBILE_SELECTED_TOKEN);
        StudyRoomBindMobileClientRespDTO respDTO = GsonUtils.fromJson(selectedJson, StudyRoomBindMobileClientRespDTO.class);
        CheckUtils.throwIfNull(respDTO, "尚未在 Token 列表中选择用于 bindMobile 接口的 Token");
        return respDTO;
    }
}
