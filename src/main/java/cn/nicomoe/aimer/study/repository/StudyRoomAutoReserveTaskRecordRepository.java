package cn.nicomoe.aimer.study.repository;

import cn.nicomoe.aimer.study.model.entity.StudyRoomAutoReserveTaskRecordDO;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

public interface StudyRoomAutoReserveTaskRecordRepository extends JpaRepository<StudyRoomAutoReserveTaskRecordDO, Long> {

    /**
     * 查询任务在指定目标日期的执行记录。 返回：记录列表
     */
    List<StudyRoomAutoReserveTaskRecordDO> findByTaskIdAndTargetDate(Long taskId, LocalDate targetDate);

    /**
     * 按记录 ID 与用户 ID 查询执行记录，不存在时返回 {@code null}。
     */
    StudyRoomAutoReserveTaskRecordDO findByIdAndUserId(Long id, Long userId);

    /**
     * 删除指定用户下指定任务的全部执行记录。
     */
    @Transactional
    @Modifying(clearAutomatically = true)
    @Query(value = "delete from StudyRoomAutoReserveTaskRecordDO r where r.userId = :userId and r.taskId in :taskIds")
    int deleteByUserIdAndTaskIdIn(@Param(value = "userId") Long userId, @Param(value = "taskIds") List<Long> taskIds);
}
