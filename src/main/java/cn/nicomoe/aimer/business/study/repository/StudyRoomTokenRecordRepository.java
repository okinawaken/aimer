package cn.nicomoe.aimer.business.study.repository;

import cn.nicomoe.aimer.business.study.model.entity.StudyRoomTokenRecordDO;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StudyRoomTokenRecordRepository extends JpaRepository<StudyRoomTokenRecordDO, Long> {

    /**
     * 按自习室用户 ID 查询记录，不存在时返回 {@code null}。
     */
    StudyRoomTokenRecordDO findByUserId(Long userId);
}
