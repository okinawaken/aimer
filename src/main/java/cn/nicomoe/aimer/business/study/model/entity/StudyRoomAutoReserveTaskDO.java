package cn.nicomoe.aimer.business.study.model.entity;

import cn.nicomoe.aimer.business.study.enums.StudyRoomAutoReserveTaskEnableStatusEnum;
import cn.nicomoe.aimer.business.study.model.bo.StudyRoomAutoReserveTaskConfigBO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAutoReserveTaskInfoDTO;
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
import java.time.LocalDate;

/**
 * 自动预约任务实体（表 {@code study_room_auto_reserve_task}）。 座位、区域、时段、星期存在 {@code task_json}；查询与索引字段独立成列。
 */
@Getter
@Setter
@ToString
@AutoMapper(target = StudyRoomAutoReserveTaskInfoDTO.class)
@DynamicInsert
@Entity
@Table(name = "study_room_auto_reserve_task",
        indexes = {
                @Index(name = "idx_user_id", columnList = "user_id")
        })
@Comment(value = "自动预约任务表")
public class StudyRoomAutoReserveTaskDO extends MetaModel {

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
     * 门店 ID
     */
    @ColumnDefault(value = "0")
    @Column(name = "venue_id", nullable = false)
    @Comment(value = "门店 ID")
    private Long venueId;

    /**
     * 门店名称（冗余，避免列表页反复调上游）
     */
    @ColumnDefault(value = "''")
    @Column(name = "venue_name", nullable = false, length = 128)
    @Comment(value = "门店名称")
    private String venueName;

    /**
     * 任务详情 JSON，结构见 {@link StudyRoomAutoReserveTaskConfigBO}
     */
    @ColumnDefault(value = "'{}'")
    @Column(name = "task_json", nullable = false, length = 4096)
    @Comment(value = "任务详情 JSON")
    private String taskJson;

    /**
     * 启用状态，见 {@link StudyRoomAutoReserveTaskEnableStatusEnum}
     */
    @JdbcTypeCode(value = SqlTypes.TINYINT)
    @ColumnDefault(value = "1")
    @Column(name = "enable_status", nullable = false)
    @Comment(value = "是否启用：0 暂停，1 启用")
    private Integer enableStatus;

    /**
     * 暂停原因
     */
    @ColumnDefault(value = "''")
    @Column(name = "pause_reason", nullable = false)
    @Comment(value = "暂停原因")
    private String pauseReason;

    /**
     * 放号基线日期，默认 1970-01-01 表示尚无基线
     */
    @ColumnDefault(value = "'1970-01-01'")
    @Column(name = "last_max_reserve_date", nullable = false)
    @Comment(value = "放号基线日期")
    private LocalDate lastMaxReserveDate;
}
