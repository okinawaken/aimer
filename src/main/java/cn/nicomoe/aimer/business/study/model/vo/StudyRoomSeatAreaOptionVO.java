package cn.nicomoe.aimer.business.study.model.vo;

import cn.nicomoe.aimer.business.study.model.dto.StudyRoomSeatAreaOptionDTO;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.util.List;

/**
 * 门店区域 / 座位下拉选项：按区域分组，区域下挂其座位列表。
 */
@Data
@AutoMapper(target = StudyRoomSeatAreaOptionDTO.class)
public class StudyRoomSeatAreaOptionVO {

    /**
     * 区域 ID
     */
    private Long areaId;

    /**
     * 区域名称
     */
    private String areaName;

    /**
     * 区域下的座位列表
     */
    private List<StudyRoomSeatOptionVO> seatList;
}
