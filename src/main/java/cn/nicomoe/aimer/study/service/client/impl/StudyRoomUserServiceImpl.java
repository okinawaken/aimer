package cn.nicomoe.aimer.study.service.client.impl;

import cn.nicomoe.aimer.study.client.http.v1.StudyRoomUserClient;
import cn.nicomoe.aimer.study.constant.StudyRoomCacheConstants;
import cn.nicomoe.aimer.study.model.dto.StudyRoomBindMobileClientReqDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomBindMobileClientRespDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomUpdateUserInfoClientReqDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomUserDetailClientRespDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomUserFeeClientRespDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomUserIndexClientRespDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomUserSignListClientRespDTO;
import cn.nicomoe.aimer.study.service.client.StudyRoomUserService;
import cn.nicomoe.aimer.util.CheckUtils;
import cn.nicomoe.aimer.util.GsonUtils;
import cn.nicomoe.aimer.util.RedisCacheUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class StudyRoomUserServiceImpl implements StudyRoomUserService {

    private final StudyRoomUserClient userClient;

    @Override
    public StudyRoomUserIndexClientRespDTO userIndex() {
        return userClient.userIndex().getData();
    }

    @Override
    public StudyRoomUserDetailClientRespDTO userDetail() {
        return userClient.userDetail().getData();
    }

    @Override
    public StudyRoomUserFeeClientRespDTO userFee() {
        return userClient.userFee().getData();
    }

    @Override
    public Integer updateUserInfo(StudyRoomUpdateUserInfoClientReqDTO form) {
        return userClient.updateUserInfo(form).getData();
    }

    @Override
    public StudyRoomBindMobileClientRespDTO bindMobile(StudyRoomBindMobileClientReqDTO form) {
        String selectedJson = RedisCacheUtils.Strings.get(StudyRoomCacheConstants.Cache.BIND_MOBILE_SELECTED_TOKEN);
        StudyRoomBindMobileClientRespDTO respDTO = GsonUtils.fromJson(selectedJson, StudyRoomBindMobileClientRespDTO.class);
        CheckUtils.throwIfNull(respDTO, "尚未在 Token 列表中选择用于 bindMobile 接口的 Token");
        return respDTO;
    }

    @Override
    public StudyRoomUserSignListClientRespDTO userSignList(Long id) {
        return userClient.userSignList(id).getData();
    }

    @Override
    public StudyRoomUserSignListClientRespDTO userSignListMore() {
        return userClient.userSignListMore().getData();
    }
}
