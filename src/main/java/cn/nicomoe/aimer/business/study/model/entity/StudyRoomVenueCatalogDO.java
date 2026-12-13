package cn.nicomoe.aimer.business.study.model.entity;

import cn.nicomoe.aimer.business.study.model.dto.StudyRoomVenueCatalogInfoDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomVenueCatalogMapDTO;
import io.github.linpeilie.annotations.AutoMapper;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
 * 自习室门店库实体（表 {@code study_room_venue_catalog}），保存门店详情接口返回的基础信息，一个门店一行。
 */
@Getter
@Setter
@ToString
@AutoMapper(target = StudyRoomVenueCatalogInfoDTO.class)
@AutoMapper(target = StudyRoomVenueCatalogMapDTO.class)
@DynamicInsert
@Entity
@Table(name = "study_room_venue_catalog",
        uniqueConstraints = @UniqueConstraint(name = "uk_venue_catalog_venue_id", columnNames = "venue_id"))
@Comment(value = "自习室门店库表")
public class StudyRoomVenueCatalogDO extends MetaModel {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 门店 ID（上游门店详情接口的 id）
     */
    @ColumnDefault(value = "0")
    @Column(name = "venue_id", nullable = false)
    @Comment(value = "门店 ID")
    private Long venueId;

    /**
     * 门店名称
     */
    @ColumnDefault(value = "''")
    @Column(name = "venue_name", nullable = false, length = 128)
    @Comment(value = "门店名称")
    private String venueName;

    /**
     * 门店地址
     */
    @ColumnDefault(value = "''")
    @Column(name = "venue_address", nullable = false, length = 512)
    @Comment(value = "门店地址")
    private String venueAddress;

    /**
     * 纬度
     */
    @ColumnDefault(value = "0")
    @Column(name = "venue_lat", nullable = false)
    @Comment(value = "纬度")
    private Double venueLat;

    /**
     * 经度
     */
    @ColumnDefault(value = "0")
    @Column(name = "venue_lng", nullable = false)
    @Comment(value = "经度")
    private Double venueLng;
}
