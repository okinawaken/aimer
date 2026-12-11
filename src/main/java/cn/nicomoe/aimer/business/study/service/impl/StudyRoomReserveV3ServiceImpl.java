package cn.nicomoe.aimer.business.study.service.impl;

import cn.nicomoe.aimer.business.study.client.StudyRoomReserveV3Client;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserReserveListClientRespDTO;
import cn.nicomoe.aimer.business.study.service.StudyRoomReserveV3Service;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 预约域（显式 token 上下文）实现：仅依赖 v3 客户端。
 */
@Service
@RequiredArgsConstructor
public class StudyRoomReserveV3ServiceImpl implements StudyRoomReserveV3Service {

    private final StudyRoomReserveV3Client reserveV3Client;

    @Override
    public StudyRoomUserReserveListClientRespDTO userReserveList(String token) {
        return reserveV3Client.userReserveList(token).getData();
    }
}
