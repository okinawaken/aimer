package cn.nicomoe.aimer.business.study.service.impl;

import cn.hutool.core.util.StrUtil;
import cn.nicomoe.aimer.business.study.enums.StudyRoomAutoReserveTaskEnableStatusEnum;
import cn.nicomoe.aimer.business.study.enums.StudyRoomAutoReserveTriggerTypeEnum;
import cn.nicomoe.aimer.business.study.model.bo.StudyRoomAutoReserveTaskConfigBO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAutoReserveTaskInfoDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAutoReserveTaskReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomVenueClientRespDTO;
import cn.nicomoe.aimer.business.study.model.entity.StudyRoomAutoReserveTaskDO;
import cn.nicomoe.aimer.business.study.model.event.StudyRoomAutoReserveExecuteEvent;
import cn.nicomoe.aimer.business.study.model.query.StudyRoomAutoReserveTaskQuery;
import cn.nicomoe.aimer.business.study.repository.StudyRoomAutoReserveTaskRepository;
import cn.nicomoe.aimer.business.study.service.StudyRoomAutoReserveTaskRecordService;
import cn.nicomoe.aimer.business.study.service.StudyRoomAutoReserveTaskService;
import cn.nicomoe.aimer.business.study.service.client.StudyRoomVenueClientService;
import cn.nicomoe.aimer.model.dto.PageResultDTO;
import cn.nicomoe.aimer.util.CheckUtils;
import cn.nicomoe.aimer.util.GsonUtils;
import cn.nicomoe.aimer.util.MapstructUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import xyz.erupt.core.view.Page;
import xyz.erupt.core.view.SimplePage;
import xyz.erupt.jpa.dao.EruptDao;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class StudyRoomAutoReserveTaskServiceImpl implements StudyRoomAutoReserveTaskService {

    private final StudyRoomAutoReserveTaskRepository taskRepository;
    private final StudyRoomAutoReserveTaskRecordService recordService;
    private final StudyRoomVenueClientService venueClientService;
    private final ApplicationEventPublisher eventPublisher;
    private final EruptDao eruptDao;

    @Override
    public PageResultDTO<StudyRoomAutoReserveTaskInfoDTO> page(Long userId, Page page, StudyRoomAutoReserveTaskQuery query) {
        SimplePage<StudyRoomAutoReserveTaskDO> taskPage = eruptDao.lambdaQuery(StudyRoomAutoReserveTaskDO.class)
                .eq(StudyRoomAutoReserveTaskDO::getUserId, userId)
                .eq(Objects.nonNull(query.getVenueId()), StudyRoomAutoReserveTaskDO::getVenueId, query.getVenueId())
                .eq(Objects.nonNull(query.getEnableStatus()), StudyRoomAutoReserveTaskDO::getEnableStatus, query.getEnableStatus())
                .orderByDesc(StudyRoomAutoReserveTaskDO::getId)
                .page(page.getPageSize(), (page.getPageIndex() - 1) * page.getPageSize());
        List<StudyRoomAutoReserveTaskInfoDTO> rows = taskPage.getList().stream().map(this::toInfoDTO).toList();
        return PageResultDTO.build(taskPage.getTotal(), rows);
    }

    @Override
    public StudyRoomAutoReserveTaskInfoDTO get(Long userId, Long id) {
        StudyRoomAutoReserveTaskDO taskDo = this.getTaskDo(id, userId);
        return this.toInfoDTO(taskDo);
    }

    @Override
    public StudyRoomAutoReserveTaskInfoDTO getById(Long id) {
        StudyRoomAutoReserveTaskDO taskDO = taskRepository.findById(id).orElse(null);
        CheckUtils.throwIfNull(taskDO, "任务不存在");
        return this.toInfoDTO(taskDO);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(Long userId, StudyRoomAutoReserveTaskReqDTO req) {
        StudyRoomVenueClientRespDTO venueClientRespDTO = venueClientService.reserveVenueDetail(req.getVenueId());
        CheckUtils.throwIfNull(venueClientRespDTO, "未查询到门店数据");
        StudyRoomAutoReserveTaskConfigBO configBO = MapstructUtils.convert(req, StudyRoomAutoReserveTaskConfigBO.class);

        StudyRoomAutoReserveTaskDO taskDO = new StudyRoomAutoReserveTaskDO();
        taskDO.setUserId(userId);
        taskDO.setVenueId(req.getVenueId());
        taskDO.setVenueName(venueClientRespDTO.getVenueName());
        taskDO.setTaskJson(GsonUtils.toJson(configBO));
        taskDO.setEnableStatus(StudyRoomAutoReserveTaskEnableStatusEnum.ENABLED.getValue());
        taskRepository.save(taskDO);
        return taskDO.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long userId, StudyRoomAutoReserveTaskReqDTO req, Long id) {
        StudyRoomAutoReserveTaskDO taskDO = this.getTaskDo(id, userId);
        StudyRoomVenueClientRespDTO venueClientRespDTO = venueClientService.reserveVenueDetail(req.getVenueId());
        CheckUtils.throwIfNull(venueClientRespDTO, "未查询到门店数据");
        StudyRoomAutoReserveTaskConfigBO configBO = MapstructUtils.convert(req, StudyRoomAutoReserveTaskConfigBO.class);

        taskDO.setVenueId(req.getVenueId());
        taskDO.setVenueName(venueClientRespDTO.getVenueName());
        taskDO.setTaskJson(GsonUtils.toJson(configBO));
        taskRepository.save(taskDO);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long userId, List<Long> ids) {
        CheckUtils.throwIfEmpty(ids, "任务 ID 不能为空");
        eruptDao.lambdaQuery(StudyRoomAutoReserveTaskDO.class)
                .eq(StudyRoomAutoReserveTaskDO::getUserId, userId)
                .in(StudyRoomAutoReserveTaskDO::getId, ids)
                .delete();
        recordService.deleteByTaskIds(userId, ids);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void pauseTask(Long userId, Long taskId, String pauseReason) {
        StudyRoomAutoReserveTaskDO task = this.getTaskDo(taskId, userId);
        task.setEnableStatus(StudyRoomAutoReserveTaskEnableStatusEnum.PAUSED.getValue());
        task.setPauseReason(pauseReason);
        taskRepository.save(task);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void resumeTask(Long userId, Long taskId) {
        StudyRoomAutoReserveTaskDO task = this.getTaskDo(taskId, userId);
        task.setEnableStatus(StudyRoomAutoReserveTaskEnableStatusEnum.ENABLED.getValue());
        task.setPauseReason(StrUtil.EMPTY);
        taskRepository.save(task);
    }

    @Override
    public void executeTask(Long userId, Long taskId) {
        StudyRoomAutoReserveTaskDO task = this.getTaskDo(taskId, userId);
        CheckUtils.throwIf(!StudyRoomAutoReserveTaskEnableStatusEnum.isEnabled(task.getEnableStatus()), "任务已暂停，请先恢复");
        eventPublisher.publishEvent(new StudyRoomAutoReserveExecuteEvent(task.getId(), StudyRoomAutoReserveTriggerTypeEnum.MANUAL.getValue()));
    }

    @Override
    public List<StudyRoomAutoReserveTaskInfoDTO> listEnabledTasks(Long userId) {
        return taskRepository.findByUserIdAndEnableStatus(userId, StudyRoomAutoReserveTaskEnableStatusEnum.ENABLED.getValue())
                .stream()
                .map(this::toInfoDTO)
                .toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void advanceLastMaxReserveDate(Long taskId, LocalDate targetDate) {
        StudyRoomAutoReserveTaskDO taskDO = eruptDao.lambdaQuery(StudyRoomAutoReserveTaskDO.class)
                .eq(StudyRoomAutoReserveTaskDO::getId, taskId)
                .one();
        if (Objects.nonNull(taskDO)) {
            LocalDate lastMaxReserveDate = taskDO.getLastMaxReserveDate();
            if (Objects.isNull(lastMaxReserveDate) || targetDate.isAfter(lastMaxReserveDate)) {
                taskDO.setLastMaxReserveDate(targetDate);
                taskRepository.save(taskDO);
            }
        }
    }

    private StudyRoomAutoReserveTaskDO getTaskDo(Long id, Long userId) {
        StudyRoomAutoReserveTaskDO taskDO = taskRepository.findByIdAndUserId(id, userId);
        CheckUtils.throwIfNull(taskDO, "任务不存在");
        return taskDO;
    }

    private StudyRoomAutoReserveTaskInfoDTO toInfoDTO(StudyRoomAutoReserveTaskDO taskDO) {
        StudyRoomAutoReserveTaskInfoDTO taskInfoDTO = MapstructUtils.convert(taskDO, StudyRoomAutoReserveTaskInfoDTO.class);
        StudyRoomAutoReserveTaskConfigBO configBO = GsonUtils.fromJson(taskDO.getTaskJson(), StudyRoomAutoReserveTaskConfigBO.class);
        if (Objects.nonNull(configBO)) {
            taskInfoDTO.setSeatId(configBO.getSeatId());
            taskInfoDTO.setSeatNumber(configBO.getSeatNumber());
            taskInfoDTO.setAreaId(configBO.getAreaId());
            taskInfoDTO.setAreaName(configBO.getAreaName());
            taskInfoDTO.setReserveStartTime(configBO.getReserveStartTime());
            taskInfoDTO.setReserveEndTime(configBO.getReserveEndTime());
            taskInfoDTO.setWeekDays(configBO.getWeekDays());
        }
        return taskInfoDTO;
    }
}
