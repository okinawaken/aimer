package cn.nicomoe.aimer.study.service.client.impl;

import cn.nicomoe.aimer.study.client.http.v1.StudyRoomVenueClient;
import cn.nicomoe.aimer.study.model.dto.StudyRoomAreaSelectClientRespDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomDouYinVenueSelectClientRespDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomReserveIndexClientRespDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomVenueClientRespDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomVenueSelectClientRespDTO;
import cn.nicomoe.aimer.study.model.query.StudyRoomReserveIndexQuery;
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
    public StudyRoomVenueClientRespDTO reserveVenueDetail(Integer venueId) {
        return venueClient.reserveVenueDetail(venueId).getData();
    }

    @Override
    public StudyRoomReserveIndexClientRespDTO reserveIndex(StudyRoomReserveIndexQuery query) {
        return venueClient.reserveIndex(query.getCurrentLng(), query.getCurrentLat(), query.getVenueName(), query.getChannelBili(), query.getAreaId()).getData();
    }

    @Override
    public StudyRoomAreaSelectClientRespDTO reserveAreaSelect() {
        return venueClient.reserveAreaSelect().getData();
    }

    @Override
    public StudyRoomVenueSelectClientRespDTO receiptVenueSelect(Double currentLng, Double currentLat) {
        return venueClient.receiptVenueSelect(currentLng, currentLat).getData();
    }

    @Override
    public StudyRoomDouYinVenueSelectClientRespDTO douYinVenueSelect(Double currentLng, Double currentLat) {
        return venueClient.douYinVenueSelect(currentLng, currentLat).getData();
    }
}
