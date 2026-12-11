package cn.nicomoe.aimer.business.study.model.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.util.List;

/**
 * 门店区域介绍
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class StudyRoomVenueRoomClientRespDTO {

    /**
     * 区域名称
     */
    private String title;

    /**
     * 区域图片
     */
    private String imagePath;

    /**
     * 区域须知
     */
    private List<StudyRoomAreaTipClientRespDTO> areaTipsList;
}
