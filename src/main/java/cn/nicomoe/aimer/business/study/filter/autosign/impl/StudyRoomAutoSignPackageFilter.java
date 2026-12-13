package cn.nicomoe.aimer.business.study.filter.autosign.impl;

import cn.nicomoe.aimer.business.study.enums.StudyRoomAutoSignFilterOrderEnum;
import cn.nicomoe.aimer.business.study.filter.FilterResultDTO;
import cn.nicomoe.aimer.business.study.filter.autosign.StudyRoomAutoSignFilter;
import cn.nicomoe.aimer.business.study.model.context.StudyRoomAutoSignContext;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomIndexClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomIndexClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserPackageClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserReserveClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomVenueClientRespDTO;
import cn.nicomoe.aimer.business.study.service.client.StudyRoomSignV2ClientService;
import cn.nicomoe.aimer.util.CheckUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * 按待签到预约的门店查签到首页，取 {@code signInUserPackage.signInUserPackageId} 作为扣费套餐。
 */
@Component
@RequiredArgsConstructor
public class StudyRoomAutoSignPackageFilter implements StudyRoomAutoSignFilter {

    private final StudyRoomSignV2ClientService signV2ClientService;

    @Override
    public int getOrder() {
        return StudyRoomAutoSignFilterOrderEnum.SIGN_IN_PACKAGE.getValue();
    }

    @Override
    public FilterResultDTO<?> doFilter(StudyRoomAutoSignContext context) {
        StudyRoomUserReserveClientRespDTO reserveClientRespDTO = context.getReserveClientRespDTO();
        StudyRoomVenueClientRespDTO venueClientRespDTO = context.getVenueClientRespDTO();

        StudyRoomIndexClientReqDTO form = new StudyRoomIndexClientReqDTO();
        form.setCurrentLng(venueClientRespDTO.getVenueLng());
        form.setCurrentLat(venueClientRespDTO.getVenueLat());
        form.setVenueId(reserveClientRespDTO.getVenueId());
        StudyRoomIndexClientRespDTO indexClientRespDTO = signV2ClientService.studyIndex(context.getUserId(), form);
        CheckUtils.throwIfNull(indexClientRespDTO, "签到首页返回为空");

        StudyRoomUserPackageClientRespDTO userPackageClientRespDTO = indexClientRespDTO.getSignInUserPackage();
        context.setUserPackageClientRespDTO(userPackageClientRespDTO);
        if (Objects.isNull(userPackageClientRespDTO)
                || Objects.isNull(userPackageClientRespDTO.getSignInUserPackageId())) {
            return FilterResultDTO.fail("未找到签到扣费套餐");
        }
        return FilterResultDTO.success(userPackageClientRespDTO);
    }
}
