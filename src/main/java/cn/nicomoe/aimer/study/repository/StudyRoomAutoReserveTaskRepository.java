package cn.nicomoe.aimer.study.repository;

import cn.nicomoe.aimer.study.model.entity.StudyRoomAutoReserveTaskDO;
import org.springframework.data.jpa.repository.JpaRepository;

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
}
