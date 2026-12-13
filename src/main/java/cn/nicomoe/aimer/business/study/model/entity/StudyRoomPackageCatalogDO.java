package cn.nicomoe.aimer.business.study.model.entity;

import cn.nicomoe.aimer.business.study.enums.StudyRoomPackageOnSaleStatusEnum;
import cn.nicomoe.aimer.business.study.enums.StudyRoomPackageShelfStatusEnum;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomPackageCatalogInfoDTO;
import io.github.linpeilie.annotations.AutoMapper;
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
@DynamicInsert
@Entity
@Table(name = "study_room_package_catalog",
        uniqueConstraints = @UniqueConstraint(name = "uk_package_id", columnNames = "package_id"),
        indexes = {
                @Index(name = "idx_package_type", columnList = "package_type"),
                @Index(name = "idx_total_hours", columnList = "total_hours")
        })
@Comment(value = "自习室套餐记录表")
public class StudyRoomPackageCatalogDO extends MetaModel {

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
     * 套餐名称
     */
    @ColumnDefault(value = "''")
    @Column(name = "package_name", nullable = false, length = 512)
    @Comment(value = "套餐名称")
    private String packageName;

    /**
     * 套餐类型编码（上游详情接口 {@code packageType}）
     */
    @ColumnDefault(value = "0")
    @Column(name = "package_type", nullable = false)
    @Comment(value = "套餐类型编码")
    private Integer packageType;

    /**
     * 套餐类型名称，取自套餐详情接口返回的 {@code packageTypeStr}，与小程序详情保持一致
     */
    @ColumnDefault(value = "''")
    @Column(name = "package_type_str", nullable = false, length = 32)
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
     * 是否在售，见 {@link StudyRoomPackageOnSaleStatusEnum}
     */
    @JdbcTypeCode(value = SqlTypes.TINYINT)
    @ColumnDefault(value = "0")
    @Column(name = "on_sale", nullable = false)
    @Comment(value = "是否在售：0 在售，1 不在售")
    private Integer onSale;

    /**
     * 实际售价（元）
     */
    @ColumnDefault(value = "0.00")
    @Column(name = "price", nullable = false, precision = 10, scale = 2)
    @Comment(value = "实际售价（元）")
    private BigDecimal price;

    /**
     * 原价（元）
     */
    @ColumnDefault(value = "0.00")
    @Column(name = "original_price", nullable = false, precision = 10, scale = 2)
    @Comment(value = "原价（元）")
    private BigDecimal originalPrice;

    /**
     * 可用时长说明，取自上游详情接口的 {@code consumeUseNumDesc}，如“30小时”“3天”“1月(请假5天)”
     */
    @ColumnDefault(value = "''")
    @Column(name = "consume_use_num_desc", nullable = false, length = 64)
    @Comment(value = "可用时长说明")
    private String consumeUseNumDesc;

    /**
     * 可用总小时数，按可用时长说明换算（小时=1、天=24、月=720）；0 表示无法换算（如计次）
     */
    @ColumnDefault(value = "0")
    @Column(name = "total_hours", nullable = false)
    @Comment(value = "可用总小时数：小时=1、天=24、月=720；0 表示无法换算")
    private Integer totalHours;

    /**
     * 限购数量，取自上游详情接口的 {@code maxPerBuyNum}
     */
    @ColumnDefault(value = "0")
    @Column(name = "max_per_buy_num", nullable = false)
    @Comment(value = "限购数量（最多购买份数）")
    private Integer maxPerBuyNum;
}
