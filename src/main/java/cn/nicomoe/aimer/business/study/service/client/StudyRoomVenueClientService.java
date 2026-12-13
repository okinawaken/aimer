package cn.nicomoe.aimer.business.study.service.client;

import cn.nicomoe.aimer.business.study.model.dto.StudyRoomVenueClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomVenueSelectClientRespDTO;

public interface StudyRoomVenueClientService {

    /**
     * 按定位查询附近门店。
     */
    StudyRoomVenueSelectClientRespDTO venueSelect(Double currentLng, Double currentLat);

    /**
     * 预约可选门店列表。
     */
    StudyRoomVenueSelectClientRespDTO reserveVenueSelect();

    /**
     * 门店详情。
     */
    StudyRoomVenueClientRespDTO reserveVenueDetail(Long venueId);
}
