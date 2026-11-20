package cn.nicomoe.aimer.study.model.entity;

import jakarta.persistence.AttributeOverride;
import jakarta.persistence.AttributeOverrides;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.annotations.Comment;
import xyz.erupt.jpa.model.MetaModel;

import java.io.Serial;

/**
 * 自习室套餐可用门店关联实体（表 {@code study_room_package_venue}），一行表示套餐覆盖一个门店， 按门店筛选套餐与展示可用门店列表时使用。
 */
@Getter
@Setter
@ToString
@Entity
@Table(name = "study_room_package_venue",
        uniqueConstraints = @UniqueConstraint(name = "uk_package_id_venue_id", columnNames = {"package_id", "venue_id"}),
        indexes = {
                @Index(name = "idx_venue_id_package_id", columnList = "venue_id,package_id")
        })
@Comment(value = "自习室套餐可用门店关联表")
@AttributeOverrides(value = {
        @AttributeOverride(name = "createTime", column = @Column(name = "create_time", nullable = false)),
        @AttributeOverride(name = "updateTime", column = @Column(name = "update_time", nullable = false))
})
public class StudyRoomPackageVenueDO extends MetaModel {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 套餐 ID
     */
    @Column(name = "package_id", nullable = false)
    @Comment(value = "套餐 ID")
    private Long packageId;

    /**
     * 门店 ID
     */
    @Column(name = "venue_id", nullable = false)
    @Comment(value = "门店 ID")
    private Long venueId;

    /**
     * 门店名称（冗余，展示用）
     */
    @Column(name = "venue_name", length = 128)
    @Comment(value = "门店名称")
    private String venueName;
}
