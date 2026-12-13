package cn.nicomoe.aimer.business.study.filter.autoreserve.impl;

import cn.hutool.core.collection.CollUtil;
import cn.nicomoe.aimer.business.study.enums.StudyRoomAutoReserveFilterOrderEnum;
import cn.nicomoe.aimer.business.study.enums.StudyRoomAutoReserveTaskRecordStatusEnum;
import cn.nicomoe.aimer.business.study.filter.FilterResultDTO;
import cn.nicomoe.aimer.business.study.filter.autoreserve.StudyRoomAutoReserveFilter;
import cn.nicomoe.aimer.business.study.model.context.StudyRoomAutoReserveContext;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAutoReserveTaskInfoDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAutoReserveTaskRecordInfoDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomReserveDateClientRespDTO;
import cn.nicomoe.aimer.business.study.service.StudyRoomAutoReserveTaskRecordService;
import cn.nicomoe.aimer.business.study.service.client.StudyRoomReserveV2ClientService;
import cn.nicomoe.aimer.util.CheckUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 计算最大可预约日期，并校验当天是否已执行、是否放出新日期。
 */
@Component
@RequiredArgsConstructor
public class StudyRoomAutoReserveTargetDateFilter implements StudyRoomAutoReserveFilter {

    private static final Pattern DATE_PREFIX_PATTERN = Pattern.compile("^\\d{4}-\\d{2}-\\d{2}");

    private final StudyRoomReserveV2ClientService reserveV2ClientService;

    private final StudyRoomAutoReserveTaskRecordService recordService;

    @Override
    public int getOrder() {
        return StudyRoomAutoReserveFilterOrderEnum.TARGET_DATE.getValue();
    }

    @Override
    public FilterResultDTO<?> doFilter(StudyRoomAutoReserveContext context) {
        StudyRoomAutoReserveTaskInfoDTO taskInfoDTO = context.getTaskInfoDTO();
        StudyRoomReserveDateClientRespDTO reserveDateClientRespDTO = reserveV2ClientService.reserveDateList(taskInfoDTO.getUserId(), taskInfoDTO.getVenueId());
        CheckUtils.throwIfNull(reserveDateClientRespDTO, "预约日期返回为空");

        LocalDate targetDate = this.resolveMaxReserveDate(reserveDateClientRespDTO);
        context.setTargetDate(targetDate);
        if (Objects.isNull(targetDate)) {
            return FilterResultDTO.fail("可预约日期列表中无有效日期");
        }
        List<StudyRoomAutoReserveTaskRecordInfoDTO> taskRecordInfoRespList = recordService.listByTaskIdAndTargetDateAndStatus(taskInfoDTO.getId(), targetDate, StudyRoomAutoReserveTaskRecordStatusEnum.SUCCESS.getValue());
        if (CollUtil.isNotEmpty(taskRecordInfoRespList)) {
            return FilterResultDTO.fail("今日已执行");
        }
        LocalDate lastMaxReserveDate = taskInfoDTO.getLastMaxReserveDate();
        if (Objects.nonNull(lastMaxReserveDate) && !targetDate.isAfter(lastMaxReserveDate)) {
            return FilterResultDTO.fail("未放出新日期的预约");
        }
        return FilterResultDTO.success(targetDate);
    }

    private LocalDate resolveMaxReserveDate(StudyRoomReserveDateClientRespDTO reserveDateClientRespDTO) {
        LocalDate maxDate = null;
        for (String reserveDate : CollUtil.emptyIfNull(reserveDateClientRespDTO.getReserveDateList())) {
            Matcher matcher = DATE_PREFIX_PATTERN.matcher(reserveDate);
            if (!matcher.find()) {
                continue;
            }
            LocalDate date = LocalDate.parse(matcher.group());
            if (Objects.isNull(maxDate) || date.isAfter(maxDate)) {
                maxDate = date;
            }
        }
        return maxDate;
    }
}
