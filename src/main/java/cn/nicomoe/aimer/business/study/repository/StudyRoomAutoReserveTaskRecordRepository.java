package cn.nicomoe.aimer.business.study.repository;

import cn.nicomoe.aimer.business.study.model.entity.StudyRoomAutoReserveTaskRecordDO;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface StudyRoomAutoReserveTaskRecordRepository extends JpaRepository<StudyRoomAutoReserveTaskRecordDO, Long> {

    /**
     * 查询任务在指定目标日期、指定状态的执行记录。 返回：记录列表
     */
    List<StudyRoomAutoReserveTaskRecordDO> findByTaskIdAndTargetDateAndStatus(Long taskId, LocalDate targetDate, Integer status);

    /**
     * 按记录 ID 与用户 ID 查询执行记录，不存在时返回 {@code null}。
     */
    StudyRoomAutoReserveTaskRecordDO findByIdAndUserId(Long id, Long userId);
}
