package cn.nicomoe.aimer.business.study.filter.autoreserve.impl;

import cn.nicomoe.aimer.business.study.enums.StudyRoomAutoReserveFilterOrderEnum;
import cn.nicomoe.aimer.business.study.enums.StudyRoomReserveStatusEnum;
import cn.nicomoe.aimer.business.study.filter.FilterResultDTO;
import cn.nicomoe.aimer.business.study.filter.autoreserve.StudyRoomAutoReserveFilter;
import cn.nicomoe.aimer.business.study.model.context.StudyRoomAutoReserveContext;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAutoReserveTaskInfoDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomReserveCheckClientRespDTO;
import cn.nicomoe.aimer.business.study.service.client.StudyRoomReserveV2ClientService;
import cn.nicomoe.aimer.util.CheckUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 预约资格校验过滤器
 */
@Component
@RequiredArgsConstructor
public class StudyRoomAutoReserveEligibilityFilter implements StudyRoomAutoReserveFilter {

    private final StudyRoomReserveV2ClientService reserveV2ClientService;

    @Override
    public FilterResultDTO<?> doFilter(StudyRoomAutoReserveContext context) {
        StudyRoomAutoReserveTaskInfoDTO taskInfoDTO = context.getTaskInfoDTO();
        StudyRoomReserveCheckClientRespDTO reserveCheckClientRespDTO = reserveV2ClientService.reserveCheck(taskInfoDTO.getUserId());
        CheckUtils.throwIfNull(reserveCheckClientRespDTO, "预约资格返回为空");

        if (!StudyRoomReserveStatusEnum.isCanReserve(reserveCheckClientRespDTO.getReserveState())) {
            return FilterResultDTO.fail("无预约资格");
        }
        return FilterResultDTO.success(reserveCheckClientRespDTO);
    }

    @Override
    public int getOrder() {
        return StudyRoomAutoReserveFilterOrderEnum.ELIGIBILITY.getValue();
    }
}
