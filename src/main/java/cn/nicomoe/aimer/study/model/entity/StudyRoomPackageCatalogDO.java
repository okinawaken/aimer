package cn.nicomoe.aimer.study.model.entity;

import cn.nicomoe.aimer.study.enums.StudyRoomPackageShelfStatusEnum;
import cn.nicomoe.aimer.study.model.dto.StudyRoomPackageCatalogInfoDTO;
import io.github.linpeilie.annotations.AutoMapper;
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
import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.Comment;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import xyz.erupt.jpa.model.MetaModel;

import java.io.Serial;
import java.math.BigDecimal;

/**
 * 自习室套餐记录实体（表 {@code study_room_package_catalog}）。 套餐库列表、门店筛选与统计均从本表读取，数据由批量生成任务按套餐 ID 区间扫描上游详情接口后落库。
 */
@Getter
@Setter
@ToString
@AutoMapper(target = StudyRoomPackageCatalogInfoDTO.class)
@Entity
@Table(name = "study_room_package_catalog",
        uniqueConstraints = @UniqueConstraint(name = "uk_package_id", columnNames = "package_id"),
        indexes = {
                @Index(name = "idx_package_type", columnList = "package_type")
        })
@Comment(value = "自习室套餐记录表")
@AttributeOverrides(value = {
        @AttributeOverride(name = "createTime", column = @Column(name = "create_time", nullable = false)),
        @AttributeOverride(name = "updateTime", column = @Column(name = "update_time", nullable = false))
})
public class StudyRoomPackageCatalogDO extends MetaModel {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 套餐 ID
     */
    @Column(name = "package_id", nullable = false)
    @Comment(value = "套餐 ID")
    private Long packageId;

    /**
     * 套餐名称
     */
    @Column(name = "package_name", length = 512)
    @Comment(value = "套餐名称")
    private String packageName;

    /**
     * 套餐类型编码（上游详情接口 {@code packageType}）
     */
    @Column(name = "package_type")
    @Comment(value = "套餐类型编码")
    private Integer packageType;

    /**
     * 套餐类型名称，取自套餐详情接口返回的 {@code packageTypeStr}，与小程序详情保持一致
     */
    @Column(name = "package_type_str", length = 32)
    @Comment(value = "套餐类型名称")
    private String packageTypeStr;

    /**
     * 上下架状态，见 {@link StudyRoomPackageShelfStatusEnum}
     */
    @JdbcTypeCode(value = SqlTypes.TINYINT)
    @ColumnDefault(value = "0")
    @Column(name = "shelf_status", nullable = false)
    @Comment(value = "上下架状态：0 上架，1 下架")
    private Integer shelfStatus;

    /**
     * 实际售价（元）
     */
    @Column(name = "price", precision = 10, scale = 2)
    @Comment(value = "实际售价（元）")
    private BigDecimal price;

    /**
     * 原价（元）
     */
    @Column(name = "original_price", precision = 10, scale = 2)
    @Comment(value = "原价（元）")
    private BigDecimal originalPrice;
}
