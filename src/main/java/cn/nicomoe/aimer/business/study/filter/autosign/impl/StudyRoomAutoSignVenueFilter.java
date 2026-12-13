package cn.nicomoe.aimer.business.study.filter.autosign.impl;

import cn.nicomoe.aimer.business.study.enums.StudyRoomAutoSignFilterOrderEnum;
import cn.nicomoe.aimer.business.study.filter.FilterResultDTO;
import cn.nicomoe.aimer.business.study.filter.autosign.StudyRoomAutoSignFilter;
import cn.nicomoe.aimer.business.study.model.context.StudyRoomAutoSignContext;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserReserveClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomVenueClientRespDTO;
import cn.nicomoe.aimer.business.study.service.client.StudyRoomVenueV2ClientService;
import cn.nicomoe.aimer.util.CheckUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 按待签到预约的门店查详情并写入上下文；后续签到首页用该门店经纬度当定位。
 */
@Component
@RequiredArgsConstructor
public class StudyRoomAutoSignVenueFilter implements StudyRoomAutoSignFilter {

    private final StudyRoomVenueV2ClientService venueV2ClientService;

    @Override
    public int getOrder() {
        return StudyRoomAutoSignFilterOrderEnum.VENUE.getValue();
    }

    @Override
    public FilterResultDTO<?> doFilter(StudyRoomAutoSignContext context) {
        StudyRoomUserReserveClientRespDTO userReserveClientRespDTO = context.getReserveClientRespDTO();
        StudyRoomVenueClientRespDTO venueClientRespDTO = venueV2ClientService.reserveVenueDetail(context.getUserId(), userReserveClientRespDTO.getVenueId());
        CheckUtils.throwIfNull(venueClientRespDTO, "门店信息返回为空");
        context.setVenueClientRespDTO(venueClientRespDTO);
        return FilterResultDTO.success(venueClientRespDTO);
    }
}
