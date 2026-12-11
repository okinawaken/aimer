package cn.nicomoe.aimer.business.study.model.vo;

import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAreaSelectClientRespDTO;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.util.List;

/**
 * 区域筛选列表（/mp/reserve/area/select）
 */
@Data
@AutoMapper(target = StudyRoomAreaSelectClientRespDTO.class)
public class StudyRoomAreaSelectVO {

    /**
     * 区域列表
     */
    private List<StudyRoomAreaVO> areaList;
}
