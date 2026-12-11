package cn.nicomoe.aimer.business.study.repository;

import cn.nicomoe.aimer.business.study.model.entity.StudyRoomPackageCatalogVenueAreaDO;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StudyRoomPackageCatalogVenueAreaRepository extends JpaRepository<StudyRoomPackageCatalogVenueAreaDO, Long> {

    /**
     * 查询指定套餐的可用座位区域关联。
     */
    List<StudyRoomPackageCatalogVenueAreaDO> findAllByPackageId(Long packageId);

    /**
     * 按套餐 ID 集合查询可用座位区域关联，用于列表页一次性组装门店与区域。
     */
    List<StudyRoomPackageCatalogVenueAreaDO> findAllByPackageIdIn(List<Long> packageIds);

    /**
     * 按套餐 ID 删除可用座位区域关联。
     */
    void deleteByPackageId(Long packageId);
}
