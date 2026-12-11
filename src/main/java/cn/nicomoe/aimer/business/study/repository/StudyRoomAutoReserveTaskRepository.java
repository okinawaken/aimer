package cn.nicomoe.aimer.business.study.repository;

import cn.nicomoe.aimer.business.study.model.entity.StudyRoomAutoReserveTaskDO;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StudyRoomAutoReserveTaskRepository extends JpaRepository<StudyRoomAutoReserveTaskDO, Long> {

    /**
     * 按用户 ID 与启用状态查询任务列表。
     */
    List<StudyRoomAutoReserveTaskDO> findByUserIdAndEnableStatus(Long userId, Integer enableStatus);

    /**
     * 按任务 ID 与用户 ID 查询任务，不存在时返回 {@code null}。
     */
    StudyRoomAutoReserveTaskDO findByIdAndUserId(Long id, Long userId);
}
