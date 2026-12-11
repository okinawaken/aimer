package cn.nicomoe.aimer.business.study.model.vo;

import cn.nicomoe.aimer.business.study.model.dto.StudyRoomVenueSimpleClientRespDTO;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

/**
 * 门店简要信息（/mp/reserve/venue/select、/mp/venue/select、签到记录里的 venue）
 */
@Data
@AutoMapper(target = StudyRoomVenueSimpleClientRespDTO.class)
public class StudyRoomVenueSimpleVO {

    /**
     * 门店ID
     */
    private Long id;

    /**
     * 门店名称
     */
    private String venueName;

    /**
     * 美团门店编码
     */
    private String meituanShopCode;

    /**
     * 美团门店名称
     */
    private String meituanShopName;

    /**
     * 抖音门店 UUID
     */
    private String openShopUuid;
}
