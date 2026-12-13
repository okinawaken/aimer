package cn.nicomoe.aimer.business.study.model.vo;

import cn.nicomoe.aimer.business.study.model.dto.StudyRoomSeatOptionDTO;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

/**
 * 门店座位下拉项。
 */
@Data
@AutoMapper(target = StudyRoomSeatOptionDTO.class)
public class StudyRoomSeatOptionVO {

    /**
     * 座位 ID，保存时作为 seatId
     */
    private Long seatId;

    /**
     * 座位号，如 独处位P10·有帘
     */
    private String seatNumber;

    /**
     * 座位状态：10 空闲 20 部分时段可约 30 不可预约
     */
    private Integer seatReserveState;

    /**
     * 状态描述（展示用）
     */
    private String seatReserveDesc;
}
