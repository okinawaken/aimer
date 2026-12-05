package cn.nicomoe.aimer.study.repository;

import cn.nicomoe.aimer.study.model.entity.StudyRoomTokenRecordDO;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StudyRoomTokenRecordRepository extends JpaRepository<StudyRoomTokenRecordDO, Long> {

    /**
     * 按自习室用户 ID 查询记录，不存在时返回 {@code null}。
     */
    StudyRoomTokenRecordDO findByUserId(Long userId);
}
