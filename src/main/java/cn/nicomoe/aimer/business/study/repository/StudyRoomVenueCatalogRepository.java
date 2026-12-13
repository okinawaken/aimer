package cn.nicomoe.aimer.business.study.repository;

import cn.nicomoe.aimer.business.study.model.entity.StudyRoomVenueCatalogDO;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StudyRoomVenueCatalogRepository extends JpaRepository<StudyRoomVenueCatalogDO, Long> {

    /**
     * 按门店 ID 查询门店信息，不存在时返回 {@code null}。
     */
    StudyRoomVenueCatalogDO findByVenueId(Long venueId);
}
