package cn.nicomoe.aimer.business.study.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.Comment;
import org.hibernate.annotations.DynamicInsert;
import xyz.erupt.jpa.model.MetaModel;

import java.io.Serial;

/**
 * 自习室套餐可用门店与座位区域关联实体（表 {@code study_room_package_catalog_venue_area}）， 一行表示套餐在某个门店下支持一个座位区域，含门店名称冗余，按门店 / 座位区域筛选套餐与展示可用门店区域时使用。
 */
@Getter
@Setter
@ToString
@DynamicInsert
@Entity
@Table(name = "study_room_package_catalog_venue_area",
        uniqueConstraints = @UniqueConstraint(name = "uk_package_id_venue_id_area_id", columnNames = {"package_id", "venue_id", "area_id"}),
        indexes = {
                @Index(name = "idx_area_id_package_id", columnList = "area_id,package_id"),
                @Index(name = "idx_venue_id_area_id_package_id", columnList = "venue_id,area_id,package_id")
        })
@Comment(value = "自习室套餐可用门店与座位区域关联表")
public class StudyRoomPackageCatalogVenueAreaDO extends MetaModel {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 套餐 ID
     */
    @ColumnDefault(value = "0")
    @Column(name = "package_id", nullable = false)
    @Comment(value = "套餐 ID")
    private Long packageId;

    /**
     * 门店 ID
     */
    @ColumnDefault(value = "0")
    @Column(name = "venue_id", nullable = false)
    @Comment(value = "门店 ID")
    private Long venueId;

    /**
     * 门店名称（冗余，展示用）
     */
    @ColumnDefault(value = "''")
    @Column(name = "venue_name", nullable = false, length = 128)
    @Comment(value = "门店名称")
    private String venueName;

    /**
     * 座位区域 ID
     */
    @ColumnDefault(value = "0")
    @Column(name = "area_id", nullable = false)
    @Comment(value = "座位区域 ID")
    private Long areaId;

    /**
     * 座位区域名称（冗余，展示用）
     */
    @ColumnDefault(value = "''")
    @Column(name = "area_name", nullable = false, length = 128)
    @Comment(value = "座位区域名称")
    private String areaName;
}
