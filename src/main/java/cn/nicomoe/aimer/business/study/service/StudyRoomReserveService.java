package cn.nicomoe.aimer.business.study.service;

import cn.nicomoe.aimer.business.study.model.dto.StudyRoomSeatAreaOptionDTO;

import java.util.List;

/**
 * 自习室预约域业务服务：在透传客户端的基础上提供派生数据。
 */
public interface StudyRoomReserveService {

    /**
     * 查询指定门店的区域 / 座位下拉选项，由今日座位图展平而来。
     */
    List<StudyRoomSeatAreaOptionDTO> listSeatOptions(Long venueId);
}
