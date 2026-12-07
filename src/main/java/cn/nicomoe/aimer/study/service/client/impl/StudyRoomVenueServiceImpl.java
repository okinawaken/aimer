package cn.nicomoe.aimer.study.service.client.impl;

import cn.nicomoe.aimer.study.client.http.v1.StudyRoomVenueClient;
import cn.nicomoe.aimer.study.model.dto.StudyRoomVenueClientRespDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomVenueSelectClientRespDTO;
import cn.nicomoe.aimer.study.service.client.StudyRoomVenueService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class StudyRoomVenueServiceImpl implements StudyRoomVenueService {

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
