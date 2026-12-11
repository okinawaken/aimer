package cn.nicomoe.aimer.business.study.model.vo;

import cn.nicomoe.aimer.business.study.model.dto.StudyRoomVenueSelectClientRespDTO;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.util.List;

/**
 * 门店下拉列表（/mp/venue/select、/mp/reserve/venue/select、/mp/receipt/venue/select）
 */
@Data
@AutoMapper(target = StudyRoomVenueSelectClientRespDTO.class)
public class StudyRoomVenueSelectVO {

    /**
     * 门店列表
     */
    private List<StudyRoomVenueSimpleVO> venueList;
}
