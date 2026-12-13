package cn.nicomoe.aimer.business.study.filter.autoreserve.impl;

import cn.nicomoe.aimer.business.study.enums.StudyRoomAutoReserveFilterOrderEnum;
import cn.nicomoe.aimer.business.study.enums.StudyRoomReserveStatusEnum;
import cn.nicomoe.aimer.business.study.filter.FilterResultDTO;
import cn.nicomoe.aimer.business.study.filter.autoreserve.StudyRoomAutoReserveFilter;
import cn.nicomoe.aimer.business.study.model.context.StudyRoomAutoReserveContext;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAutoReserveTaskInfoDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomVenueClientRespDTO;
import cn.nicomoe.aimer.business.study.service.client.StudyRoomVenueV2ClientService;
import cn.nicomoe.aimer.util.CheckUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 查门店详情并校验是否可预约，结果写入执行上下文。
 */
@Component
@RequiredArgsConstructor
public class StudyRoomAutoReserveVenueFilter implements StudyRoomAutoReserveFilter {

    private final StudyRoomVenueV2ClientService venueV2ClientService;

    @Override
    public int getOrder() {
        return StudyRoomAutoReserveFilterOrderEnum.VENUE.getValue();
    }

    @Override
    public FilterResultDTO<?> doFilter(StudyRoomAutoReserveContext context) {
        StudyRoomAutoReserveTaskInfoDTO taskInfoDTO = context.getTaskInfoDTO();
        StudyRoomVenueClientRespDTO venueClientRespDTO = venueV2ClientService.reserveVenueDetail(taskInfoDTO.getUserId(), taskInfoDTO.getVenueId());
        CheckUtils.throwIfNull(venueClientRespDTO, "门店数据返回为空");
        context.setVenueClientRespDTO(venueClientRespDTO);
        if (!StudyRoomReserveStatusEnum.isCanReserve(venueClientRespDTO.getVenueReserveState())) {
            return FilterResultDTO.fail("门店当前不可预约");
        }
        return FilterResultDTO.success(venueClientRespDTO);
    }
}
