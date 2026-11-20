package cn.nicomoe.aimer.study.service.client.impl;

import cn.nicomoe.aimer.study.client.http.v2.StudyRoomVenueV2Client;
import cn.nicomoe.aimer.study.model.dto.StudyRoomVenueClientRespDTO;
import cn.nicomoe.aimer.study.service.client.StudyRoomVenueV2Service;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 门店域（显式用户上下文）实现：仅依赖 v2 客户端。
 */
@Service
@RequiredArgsConstructor
public class StudyRoomVenueV2ServiceImpl implements StudyRoomVenueV2Service {

    private final StudyRoomVenueV2Client venueV2Client;

    @Override
    public StudyRoomVenueClientRespDTO reserveVenueDetail(Integer venueId, Long userId) {
        return venueV2Client.reserveVenueDetail(venueId, userId).getData();
    }
}
