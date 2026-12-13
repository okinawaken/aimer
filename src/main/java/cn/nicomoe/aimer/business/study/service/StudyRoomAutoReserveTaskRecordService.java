package cn.nicomoe.aimer.business.study.service;

import cn.nicomoe.aimer.model.dto.PageResultDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAutoReserveTaskRecordInfoDTO;
import cn.nicomoe.aimer.business.study.model.query.StudyRoomAutoReserveTaskRecordQuery;
import xyz.erupt.core.view.Page;

import java.time.LocalDate;
import java.util.List;

/**
 * 自动预约执行记录服务。
 */
public interface StudyRoomAutoReserveTaskRecordService {

    /**
     * 分页查询指定用户的执行记录，分页参数使用 Erupt 的 {@link Page}，结果返回 {@link PageResultDTO}。
     */
    PageResultDTO<StudyRoomAutoReserveTaskRecordInfoDTO> page(Long userId, Page page, StudyRoomAutoReserveTaskRecordQuery query);

    /**
     * 查询指定用户的执行记录详情。
     */
    StudyRoomAutoReserveTaskRecordInfoDTO get(Long userId, Long id);

    /**
     * 批量删除指定用户任务的全部执行历史，供任务硬删时级联使用。
     */
    void deleteByTaskIds(Long userId, List<Long> taskIds);

    /**
     * 写入一条执行记录。
     */
    void saveRecord(StudyRoomAutoReserveTaskRecordInfoDTO taskRecordDTO);

    /**
     * 查询任务在指定目标日期、指定状态的执行记录。
     */
    List<StudyRoomAutoReserveTaskRecordInfoDTO> listByTaskIdAndTargetDateAndStatus(Long taskId, LocalDate targetDate, Integer status);
}
