package cn.nicomoe.aimer.business.study.filter.autosignout.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.nicomoe.aimer.business.study.enums.StudyRoomAutoSignOutFilterOrderEnum;
import cn.nicomoe.aimer.business.study.filter.FilterResultDTO;
import cn.nicomoe.aimer.business.study.filter.autosignout.StudyRoomAutoSignOutFilter;
import cn.nicomoe.aimer.business.study.model.context.StudyRoomAutoSignOutContext;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomIndexClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomIndexClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserSignClientRespDTO;
import cn.nicomoe.aimer.business.study.service.client.StudyRoomSignV2ClientService;
import cn.nicomoe.aimer.util.CheckUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * 在座签到记录查询过滤器
 */
@Component
@RequiredArgsConstructor
public class StudyRoomAutoSignOutActiveSessionFilter implements StudyRoomAutoSignOutFilter {

    private final StudyRoomSignV2ClientService signV2ClientService;

    @Override
    public int getOrder() {
        return StudyRoomAutoSignOutFilterOrderEnum.SESSION.getValue();
    }

    @Override
    public FilterResultDTO<?> doFilter(StudyRoomAutoSignOutContext context) {
        StudyRoomIndexClientReqDTO form = new StudyRoomIndexClientReqDTO();
        StudyRoomIndexClientRespDTO indexClientRespDTO = signV2ClientService.studyIndex(context.getUserId(), form);
        context.setIndexClientRespDTO(indexClientRespDTO);
        CheckUtils.throwIfNull(indexClientRespDTO, "签到首页返回为空");

        if (!Objects.equals(indexClientRespDTO.getHasSeat(), 1)) {
            return FilterResultDTO.fail("当前不在座");
        }
        if (Objects.isNull(indexClientRespDTO.getUserSign())) {
            return FilterResultDTO.fail("当前无签到记录");
        }
        if (Objects.isNull(indexClientRespDTO.getSignInUserPackage())) {
            return FilterResultDTO.fail("未找到可用结算套餐");
        }
        if (CollUtil.isEmpty(indexClientRespDTO.getUserSignInfoList())) {
            return FilterResultDTO.fail("未找到可用结算套餐");
        }
        Long userSignId = indexClientRespDTO.getUserSignId();
        StudyRoomUserSignClientRespDTO currentSign = CollUtil.emptyIfNull(indexClientRespDTO.getUserSignInfoList()).stream()
                .filter(sign -> Objects.equals(sign.getId(), userSignId))
                .findFirst()
                .orElse(null);
        if (Objects.isNull(currentSign)) {
            return FilterResultDTO.fail("未找到当前签到记录");
        }
        LocalDateTime now = LocalDateTime.now();
        String signOutExpectTimeStr = now.getYear() + "-" + currentSign.getSignOutExpectTimeStr();
        LocalDateTime signOutExpectTime = LocalDateTimeUtil.parse(signOutExpectTimeStr, "yyyy-MM-dd HH:mm");
        if (now.isBefore(signOutExpectTime)) {
            return FilterResultDTO.fail("未到预计签退时间");
        }
        return FilterResultDTO.success(indexClientRespDTO);
    }
}
