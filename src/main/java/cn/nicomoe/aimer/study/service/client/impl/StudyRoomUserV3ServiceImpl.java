package cn.nicomoe.aimer.study.service.client.impl;

import cn.nicomoe.aimer.study.client.http.v3.StudyRoomUserV3Client;
import cn.nicomoe.aimer.study.model.dto.StudyRoomUserDetailClientRespDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomUserSignListClientRespDTO;
import cn.nicomoe.aimer.study.service.client.StudyRoomUserV3Service;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 用户域（显式 token 上下文）实现：仅依赖 v3 客户端。
 */
@Service
@RequiredArgsConstructor
public class StudyRoomUserV3ServiceImpl implements StudyRoomUserV3Service {

    private final StudyRoomUserV3Client userV3Client;

    @Override
    public StudyRoomUserDetailClientRespDTO userDetail(String token) {
        return userV3Client.userDetail(token).getData();
    }

    @Override
    public StudyRoomUserSignListClientRespDTO userSignList(Long id, String token) {
        return userV3Client.userSignList(id, token).getData();
    }

    @Override
    public StudyRoomUserSignListClientRespDTO userSignListMore(String token) {
        return userV3Client.userSignListMore(token).getData();
    }
}
