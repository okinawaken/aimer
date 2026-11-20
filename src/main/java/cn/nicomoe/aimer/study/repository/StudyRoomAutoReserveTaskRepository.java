package cn.nicomoe.aimer.study.repository;

import cn.nicomoe.aimer.study.model.entity.StudyRoomAutoReserveTaskDO;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

public interface StudyRoomAutoReserveTaskRepository extends JpaRepository<StudyRoomAutoReserveTaskDO, Long> {

    /**
     * 按启用状态查询任务列表。 返回：任务列表
     */
    List<StudyRoomAutoReserveTaskDO> findByEnableStatus(Integer enableStatus);

    /**
     * 按任务 ID 与用户 ID 查询任务，不存在时返回 {@code null}。
     */
    StudyRoomAutoReserveTaskDO findByIdAndUserId(Long id, Long userId);

    /**
     * 删除指定用户下的指定任务。
     */
    @Transactional
    @Modifying(clearAutomatically = true)
    @Query(value = "delete from StudyRoomAutoReserveTaskDO t where t.userId = :userId and t.id in :ids")
    int deleteByUserIdAndIdIn(@Param(value = "userId") Long userId, @Param(value = "ids") List<Long> ids);

    /**
     * 条件推进放号基线日期，仅当目标日期大于当前基线时才更新。
     */
    @Transactional
    @Modifying
    @Query(value = "update StudyRoomAutoReserveTaskDO t set t.lastMaxReserveDate = :targetDate where t.id = :taskId and (t.lastMaxReserveDate is null or t.lastMaxReserveDate < :targetDate)")
    void advanceLastMaxReserveDate(@Param(value = "taskId") Long taskId, @Param(value = "targetDate") LocalDate targetDate);
}
