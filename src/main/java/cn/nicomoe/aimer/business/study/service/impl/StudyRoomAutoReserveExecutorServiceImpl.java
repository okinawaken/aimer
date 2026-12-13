package cn.nicomoe.aimer.business.study.service.impl;

import cn.hutool.core.util.StrUtil;
import cn.nicomoe.aimer.business.study.constant.StudyRoomCacheConstants;
import cn.nicomoe.aimer.business.study.enums.StudyRoomAutoReserveTaskRecordStatusEnum;
import cn.nicomoe.aimer.business.study.filter.FilterResultDTO;
import cn.nicomoe.aimer.business.study.filter.autoreserve.StudyRoomAutoReserveFilterChain;
import cn.nicomoe.aimer.business.study.model.context.StudyRoomAutoReserveContext;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAutoReserveTaskInfoDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAutoReserveTaskRecordInfoDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomReserveConfirmClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomReserveConfirmClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomSeatClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomVenueClientRespDTO;
import cn.nicomoe.aimer.business.study.model.event.StudyRoomBarkNotifyEvent;
import cn.nicomoe.aimer.business.study.service.StudyRoomAutoReserveExecutorService;
import cn.nicomoe.aimer.business.study.service.StudyRoomAutoReserveTaskRecordService;
import cn.nicomoe.aimer.business.study.service.StudyRoomAutoReserveTaskService;
import cn.nicomoe.aimer.business.study.service.client.StudyRoomReserveV2ClientService;
import cn.nicomoe.aimer.util.CheckUtils;
import cn.nicomoe.aimer.util.GsonUtils;
import cn.nicomoe.aimer.util.RedisLockUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class StudyRoomAutoReserveExecutorServiceImpl implements StudyRoomAutoReserveExecutorService {

    private final StudyRoomReserveV2ClientService reserveV2ClientService;
    private final StudyRoomAutoReserveTaskService taskService;
    private final StudyRoomAutoReserveTaskRecordService recordService;
    private final StudyRoomAutoReserveFilterChain filterChain;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    public void execute(Long taskId, Integer triggerType) {
        StudyRoomAutoReserveTaskInfoDTO taskInfoDTO = taskService.getById(taskId);

        String lockKey = StudyRoomCacheConstants.Lock.autoReserveExecute(taskId);
        if (!RedisLockUtils.Locks.tryLockWithWatchdog(lockKey)) {
            log.error("自动预约任务正在执行中，加锁失败，忽略，taskId={}，triggerType={}", taskId, triggerType);
            return;
        }

        StudyRoomAutoReserveContext context = new StudyRoomAutoReserveContext(taskInfoDTO, triggerType);

        try {
            FilterResultDTO<?> filterResultDTO = filterChain.doFilter(context);
            if (!filterResultDTO.isSuccess()) {
                log.info("自动预约任务被过滤，taskId={}，triggerType={}, context={}，过滤原因={}", taskId, triggerType, GsonUtils.toJson(context), filterResultDTO.getErrorMsg());
                StudyRoomAutoReserveTaskRecordInfoDTO taskRecordDTO = this.buildTaskRecordDTO(context, StudyRoomAutoReserveTaskRecordStatusEnum.SKIPPED, filterResultDTO.getErrorMsg());
                recordService.saveRecord(taskRecordDTO);
                return;
            }

            LocalDate targetDate = context.getTargetDate();
            StudyRoomVenueClientRespDTO venueRespDTO = context.getVenueClientRespDTO();
            StudyRoomSeatClientRespDTO seatRespDTO = context.getSeatClientRespDTO();

            StudyRoomReserveConfirmClientReqDTO reqDTO = new StudyRoomReserveConfirmClientReqDTO();
            reqDTO.setSeatId(seatRespDTO.getId());
            reqDTO.setReserveDateStr(targetDate);
            reqDTO.setReserveStartTimeStr(taskInfoDTO.getReserveStartTime());
            reqDTO.setReserveEndTimeStr(taskInfoDTO.getReserveEndTime());
            reqDTO.setCurrentLng(venueRespDTO.getVenueLng());
            reqDTO.setCurrentLat(venueRespDTO.getVenueLat());
            reqDTO.setReserveAnotherFlag(0);
            StudyRoomReserveConfirmClientRespDTO reserveConfirmClientRespDTO = reserveV2ClientService.reserveV2SeatConfirm(taskInfoDTO.getUserId(), reqDTO);
            CheckUtils.throwIfNull(reserveConfirmClientRespDTO, "提交预约返回结果为空");
            context.setReserveConfirmClientRespDTO(reserveConfirmClientRespDTO);

            taskService.advanceLastMaxReserveDate(taskId, context.getTargetDate());
            StudyRoomAutoReserveTaskRecordInfoDTO taskRecordDTO = this.buildTaskRecordDTO(context, StudyRoomAutoReserveTaskRecordStatusEnum.SUCCESS, StrUtil.EMPTY);
            recordService.saveRecord(taskRecordDTO);
            eventPublisher.publishEvent(new StudyRoomBarkNotifyEvent(taskInfoDTO.getUserId(), "自动预约成功", StrUtil.format("日期：{}\n门店：{}\n座位：{}\n时段：{}-{}", context.getTargetDate(), taskInfoDTO.getVenueName(), seatRespDTO.getSeatNumber(), taskInfoDTO.getReserveStartTime(), taskInfoDTO.getReserveEndTime())));
        } catch (Exception e) {
            log.error("自动预约任务执行失败，taskId={}，triggerType={}, context={}", taskId, triggerType, GsonUtils.toJson(context), e);
            StudyRoomAutoReserveTaskRecordInfoDTO taskRecordDTO = this.buildTaskRecordDTO(context, StudyRoomAutoReserveTaskRecordStatusEnum.FAILED, e.getMessage());
            recordService.saveRecord(taskRecordDTO);
            eventPublisher.publishEvent(new StudyRoomBarkNotifyEvent(taskInfoDTO.getUserId(), "自动预约失败", e.getMessage()));
        } finally {
            RedisLockUtils.Locks.unlock(lockKey);
        }
    }

    /**
     * 构建执行记录响应对象。
     */
    private StudyRoomAutoReserveTaskRecordInfoDTO buildTaskRecordDTO(StudyRoomAutoReserveContext context, StudyRoomAutoReserveTaskRecordStatusEnum statusEnum, String errorMsg) {
        StudyRoomAutoReserveTaskRecordInfoDTO taskRecordDTO = new StudyRoomAutoReserveTaskRecordInfoDTO();
        taskRecordDTO.setTriggerType(context.getTriggerType());
        taskRecordDTO.setTargetDate(context.getTargetDate());
        taskRecordDTO.setStatus(statusEnum.getValue());
        taskRecordDTO.setFailMsg(errorMsg);

        StudyRoomAutoReserveTaskInfoDTO taskInfoDTO = context.getTaskInfoDTO();
        if (Objects.nonNull(taskInfoDTO)) {
            taskRecordDTO.setTaskId(taskInfoDTO.getId());
            taskRecordDTO.setUserId(taskInfoDTO.getUserId());
            taskRecordDTO.setTimeRange(taskInfoDTO.getReserveStartTime() + "-" + taskInfoDTO.getReserveEndTime());
        }
        StudyRoomSeatClientRespDTO seatRespDTO = context.getSeatClientRespDTO();
        if (Objects.nonNull(seatRespDTO)) {
            taskRecordDTO.setSeatId(seatRespDTO.getId());
            taskRecordDTO.setSeatNumber(seatRespDTO.getSeatNumber());
        }
        StudyRoomReserveConfirmClientRespDTO confirmRespDTO = context.getReserveConfirmClientRespDTO();
        if (Objects.nonNull(confirmRespDTO)) {
            taskRecordDTO.setUserReserveId(confirmRespDTO.getId());
        }
        return taskRecordDTO;
    }
}
