package cn.nicomoe.aimer.business.study.model.entity;

import cn.nicomoe.aimer.business.study.enums.StudyRoomOrderConfirmStatusEnum;
import cn.nicomoe.aimer.business.study.enums.StudyRoomPackageTypeEnum;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomOrderConfirmRecordInfoDTO;
import io.github.linpeilie.annotations.AutoMapper;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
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

/**
 * 自习室下单确认记录实体（表 {@code study_room_order_confirm_record}），记录用户入口每次下单的请求与结果，成功失败均落库。
 */
@Getter
@Setter
@ToString
@AutoMapper(target = StudyRoomOrderConfirmRecordInfoDTO.class)
@DynamicInsert
@Entity
@Table(name = "study_room_order_confirm_record",
        indexes = {
                @Index(name = "idx_user_id", columnList = "user_id")
        })
@Comment(value = "自习室下单确认记录表")
public class StudyRoomOrderConfirmRecordDO extends MetaModel {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 系统用户 ID
     */
    @ColumnDefault(value = "0")
    @Column(name = "user_id", nullable = false)
    @Comment(value = "系统用户 ID")
    private Long userId;

    /**
     * 小程序用户名称
     */
    @ColumnDefault(value = "''")
    @Column(name = "user_name", nullable = false, length = 64)
    @Comment(value = "小程序用户名称")
    private String userName;

    /**
     * 小程序用户昵称
     */
    @ColumnDefault(value = "''")
    @Column(name = "nickname", nullable = false, length = 64)
    @Comment(value = "小程序用户昵称")
    private String nickname;

    /**
     * 小程序用户手机号
     */
    @ColumnDefault(value = "''")
    @Column(name = "mobile", nullable = false, length = 20)
    @Comment(value = "小程序用户手机号")
    private String mobile;

    /**
     * 套餐 ID
     */
    @ColumnDefault(value = "0")
    @Column(name = "package_id", nullable = false)
    @Comment(value = "套餐 ID")
    private Long packageId;

    /**
     * 套餐类型编码，见 {@link StudyRoomPackageTypeEnum}
     */
    @ColumnDefault(value = "0")
    @Column(name = "package_type", nullable = false)
    @Comment(value = "套餐类型编码")
    private Integer packageType;

    /**
     * 套餐名称
     */
    @ColumnDefault(value = "''")
    @Column(name = "package_name", nullable = false, length = 512)
    @Comment(value = "套餐名称")
    private String packageName;

    /**
     * 购买数量
     */
    @ColumnDefault(value = "0")
    @Column(name = "purchase_num", nullable = false)
    @Comment(value = "购买数量")
    private Integer purchaseNum;

    /**
     * 完整下单请求 JSON，对应 {@link cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyV2PackageConfirmClientReqDTO}
     */
    @ColumnDefault(value = "'{}'")
    @Column(name = "request_json", nullable = false, length = 4096)
    @Comment(value = "完整下单请求 JSON")
    private String requestJson;

    /**
     * 下单返回 JSON，对应 {@link cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyOrderClientRespDTO}，失败时为空
     */
    @ColumnDefault(value = "'{}'")
    @Column(name = "response_json", nullable = false, length = 4096)
    @Comment(value = "下单返回 JSON")
    private String responseJson;

    /**
     * 失败原因，成功时为空
     */
    @ColumnDefault(value = "''")
    @Column(name = "error_message", nullable = false, length = 4096)
    @Comment(value = "失败原因")
    private String errorMessage;

    /**
     * 下单状态，见 {@link StudyRoomOrderConfirmStatusEnum}
     */
    @JdbcTypeCode(value = SqlTypes.TINYINT)
    @ColumnDefault(value = "0")
    @Column(name = "status", nullable = false)
    @Comment(value = "下单状态：0 成功，1 失败")
    private Integer status;
}
