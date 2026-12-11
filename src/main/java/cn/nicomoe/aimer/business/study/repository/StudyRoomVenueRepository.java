package cn.nicomoe.aimer.business.study.repository;

import cn.nicomoe.aimer.business.study.model.entity.StudyRoomVenueDO;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StudyRoomVenueRepository extends JpaRepository<StudyRoomVenueDO, Long> {

    /**
     * 按门店 ID 查询门店信息，不存在时返回 {@code null}。
     */
    StudyRoomVenueDO findByVenueId(Long venueId);
}
