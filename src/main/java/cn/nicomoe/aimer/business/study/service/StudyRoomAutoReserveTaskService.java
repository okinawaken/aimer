package cn.nicomoe.aimer.business.study.service;

import cn.nicomoe.aimer.model.dto.PageResultDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAutoReserveTaskInfoDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAutoReserveTaskReqDTO;
import cn.nicomoe.aimer.business.study.model.query.StudyRoomAutoReserveTaskQuery;
import xyz.erupt.core.view.Page;

import java.time.LocalDate;
import java.util.List;

/**
 * 自动预约任务服务。
 */
public interface StudyRoomAutoReserveTaskService {

    /**
     * 分页查询指定用户的任务列表，分页参数使用 Erupt 的 {@link Page}，结果返回 {@link PageResultDTO}。
     */
    PageResultDTO<StudyRoomAutoReserveTaskInfoDTO> page(Long userId, Page page, StudyRoomAutoReserveTaskQuery query);

    /**
     * 查询指定用户的任务详情。
     */
    StudyRoomAutoReserveTaskInfoDTO get(Long userId, Long id);

    /**
     * 按主键查询任务详情，供执行器等无登录上下文的内部流程使用，不做归属校验。
     */
    StudyRoomAutoReserveTaskInfoDTO getById(Long id);

    /**
     * 创建任务。
     */
    Long create(Long userId, StudyRoomAutoReserveTaskReqDTO req);

    /**
     * 修改任务。
     */
    void update(Long userId, StudyRoomAutoReserveTaskReqDTO req, Long id);

    /**
     * 删除任务（级联删除执行记录）。
     */
    void delete(Long userId, List<Long> ids);

    /**
     * 以指定原因暂停任务。
     */
    void pauseTask(Long userId, Long taskId, String pauseReason);

    /**
     * 恢复任务。
     */
    void resumeTask(Long userId, Long taskId);

    /**
     * 手动执行一次。
     */
    void executeTask(Long userId, Long taskId);

    /**
     * 查询指定用户启用中的任务。
     */
    List<StudyRoomAutoReserveTaskInfoDTO> listEnabledTasks(Long userId);

    /**
     * 条件推进放号基线日期。
     */
    void advanceLastMaxReserveDate(Long taskId, LocalDate targetDate);
}
