package cn.nicomoe.aimer.study.service.client.impl;

import cn.nicomoe.aimer.study.client.http.v3.StudyRoomPackageV3Client;
import cn.nicomoe.aimer.study.model.dto.StudyRoomUserOrderListClientRespDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomUserPackageListClientRespDTO;
import cn.nicomoe.aimer.study.service.client.StudyRoomPackageV3Service;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 套餐域（显式 token 上下文）实现：仅依赖 v3 客户端。
 */
@Service
@RequiredArgsConstructor
public class StudyRoomPackageV3ServiceImpl implements StudyRoomPackageV3Service {

    private final StudyRoomPackageV3Client packageV3Client;

    @Override
    public StudyRoomUserPackageListClientRespDTO userPackageList(String token) {
        return packageV3Client.userPackageList(token).getData();
    }

    @Override
    public StudyRoomUserOrderListClientRespDTO userOrderList(String token) {
        return packageV3Client.userOrderList(token).getData();
    }
}
