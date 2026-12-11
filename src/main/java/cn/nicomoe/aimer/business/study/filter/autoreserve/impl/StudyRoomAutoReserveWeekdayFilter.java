package cn.nicomoe.aimer.business.study.filter.autoreserve.impl;

import cn.hutool.core.collection.CollUtil;
import cn.nicomoe.aimer.business.study.enums.StudyRoomAutoReserveFilterOrderEnum;
import cn.nicomoe.aimer.business.study.filter.FilterResultDTO;
import cn.nicomoe.aimer.business.study.filter.autoreserve.StudyRoomAutoReserveFilter;
import cn.nicomoe.aimer.business.study.model.context.StudyRoomAutoReserveContext;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAutoReserveTaskInfoDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

/**
 * 执行星期过滤器
 */
@Component
@RequiredArgsConstructor
public class StudyRoomAutoReserveWeekdayFilter implements StudyRoomAutoReserveFilter {

    @Override
    public int getOrder() {
        return StudyRoomAutoReserveFilterOrderEnum.WEEKDAY.getValue();
    }

    @Override
    public FilterResultDTO<?> doFilter(StudyRoomAutoReserveContext context) {
        LocalDate targetDate = context.getTargetDate();
        StudyRoomAutoReserveTaskInfoDTO taskInfoDTO = context.getTaskInfoDTO();
        if (!CollUtil.contains(taskInfoDTO.getWeekDays(), targetDate.getDayOfWeek().getValue())) {
            return FilterResultDTO.fail("目标日期不在执行计划内");
        }
        return FilterResultDTO.success(targetDate);
    }
}
