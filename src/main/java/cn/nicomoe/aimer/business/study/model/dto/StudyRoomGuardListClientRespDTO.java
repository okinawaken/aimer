package cn.nicomoe.aimer.business.study.model.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.util.List;

/**
 * 门店门禁区域列表（/mp/guard/select）
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class StudyRoomGuardListClientRespDTO {

    /**
     * 门禁区域列表
     */
    private List<StudyRoomGuardClientRespDTO> guardList;

}
