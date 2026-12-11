package cn.nicomoe.aimer.business.study.repository;

import cn.nicomoe.aimer.business.study.model.entity.StudyRoomPackageCatalogDO;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StudyRoomPackageCatalogRepository extends JpaRepository<StudyRoomPackageCatalogDO, Long> {

    /**
     * 按套餐 ID 查询记录，不存在时返回 {@code null}。
     */
    StudyRoomPackageCatalogDO findByPackageId(Long packageId);
}
