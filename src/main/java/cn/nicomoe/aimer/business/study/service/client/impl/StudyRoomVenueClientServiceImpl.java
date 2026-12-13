package cn.nicomoe.aimer.business.study.service.client.impl;

import cn.nicomoe.aimer.business.study.client.StudyRoomVenueClient;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomVenueClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomVenueSelectClientRespDTO;
import cn.nicomoe.aimer.business.study.service.client.StudyRoomVenueClientService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class StudyRoomVenueClientServiceImpl implements StudyRoomVenueClientService {

    private final StudyRoomVenueClient venueClient;

    @Override
    public StudyRoomVenueSelectClientRespDTO venueSelect(Double currentLng, Double currentLat) {
        return venueClient.venueSelect(currentLng, currentLat).getData();
    }

    @Override
    public StudyRoomVenueSelectClientRespDTO reserveVenueSelect() {
        return venueClient.reserveVenueSelect().getData();
    }

    @Override
    public StudyRoomVenueClientRespDTO reserveVenueDetail(Long venueId) {
        return venueClient.reserveVenueDetail(venueId).getData();
    }
}
