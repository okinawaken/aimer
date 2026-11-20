package cn.nicomoe.aimer.study.repository;

import cn.nicomoe.aimer.study.model.entity.StudyRoomPackageVenueDO;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

public interface StudyRoomPackageVenueRepository extends JpaRepository<StudyRoomPackageVenueDO, Long> {

    /**
     * 查询指定套餐的可用门店关联。
     */
    List<StudyRoomPackageVenueDO> findAllByPackageId(Long packageId);

    /**
     * 按套餐 ID 集合查询可用门店关联，用于列表页一次性组装门店列表。
     */
    List<StudyRoomPackageVenueDO> findAllByPackageIdIn(List<Long> packageIds);

    /**
     * 按门店 ID 查询关联的套餐 ID 集合，用于按门店筛选套餐。
     */
    @Query(value = "select distinct v.packageId from StudyRoomPackageVenueDO v where v.venueId = :venueId")
    List<Long> findPackageIdsByVenueId(@Param(value = "venueId") Long venueId);

    /**
     * 删除指定套餐的全部门店关联，批量生成重建关联前清理旧数据。
     */
    @Transactional
    @Modifying(clearAutomatically = true)
    @Query(value = "delete from StudyRoomPackageVenueDO v where v.packageId = :packageId")
    int deleteAllByPackageId(@Param(value = "packageId") Long packageId);
}
