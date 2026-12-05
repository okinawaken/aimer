package cn.nicomoe.aimer.study.repository;

import cn.nicomoe.aimer.study.model.entity.StudyRoomPackageCatalogDO;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface StudyRoomPackageCatalogRepository extends JpaRepository<StudyRoomPackageCatalogDO, Long> {

    /**
     * 按套餐 ID 查询记录，不存在时返回 {@code null}。
     */
    StudyRoomPackageCatalogDO findByPackageId(Long packageId);

    /**
     * 查询当前已落库的最大套餐 ID，表为空时返回 {@code null}。
     */
    @Query("select max(r.packageId) from StudyRoomPackageCatalogDO r")
    Long findMaxPackageId();

    /**
     * 按套餐类型分组统计数量，按类型编码升序返回。shelfStatus、onSale 为 null 时分别统计全部上下架、在售状态。
     */
    @Query(value = "select r.packageType, count(r) from StudyRoomPackageCatalogDO r "
            + "where (:shelfStatus is null or r.shelfStatus = :shelfStatus) "
            + "and (:onSale is null or r.onSale = :onSale) "
            + "group by r.packageType order by r.packageType")
    List<Object[]> countGroupByPackageType(@Param(value = "shelfStatus") Integer shelfStatus,
                                           @Param(value = "onSale") Integer onSale);

    /**
     * 查询各套餐类型已落库的类型名称（同一编码取任意非空值，用于覆盖历史记录缺失名称的情况）。
     */
    @Query(value = "select distinct r.packageType, r.packageTypeStr from StudyRoomPackageCatalogDO r where r.packageTypeStr is not null and r.packageTypeStr <> ''")
    List<Object[]> listDistinctPackageTypeStr();
}
