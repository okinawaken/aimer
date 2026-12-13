package cn.nicomoe.aimer.business.study.filter.autosignout.impl;

import cn.nicomoe.aimer.business.study.enums.StudyRoomAutoSignOutFilterOrderEnum;
import cn.nicomoe.aimer.business.study.filter.FilterResultDTO;
import cn.nicomoe.aimer.business.study.filter.autosignout.StudyRoomAutoSignOutFilter;
import cn.nicomoe.aimer.business.study.model.context.StudyRoomAutoSignOutContext;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomIndexClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomVenueClientRespDTO;
import cn.nicomoe.aimer.business.study.service.client.StudyRoomVenueV2ClientService;
import cn.nicomoe.aimer.util.CheckUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 门店坐标解析过滤器
 */
@Component
@RequiredArgsConstructor
public class StudyRoomAutoSignOutVenueFilter implements StudyRoomAutoSignOutFilter {

    private final StudyRoomVenueV2ClientService venueV2ClientService;

    @Override
    public int getOrder() {
        return StudyRoomAutoSignOutFilterOrderEnum.VENUE.getValue();
    }

    @Override
    public FilterResultDTO<?> doFilter(StudyRoomAutoSignOutContext context) {
        StudyRoomIndexClientRespDTO indexClientRespDTO = context.getIndexClientRespDTO();
        StudyRoomVenueClientRespDTO venueClientRespDTO = venueV2ClientService.reserveVenueDetail(context.getUserId(), indexClientRespDTO.getUserSign().getVenueId());
        CheckUtils.throwIfNull(venueClientRespDTO, "门店信息返回为空");
        context.setVenueClientRespDTO(venueClientRespDTO);
        return FilterResultDTO.success(venueClientRespDTO);
    }
}
