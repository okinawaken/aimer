package cn.nicomoe.aimer.business.study.model.vo;

import cn.nicomoe.aimer.business.study.model.dto.StudyRoomPackageCatalogVenueAreaDTO;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

/**
 * 套餐可用座位区域响应视图。
 */
@Data
@AutoMapper(target = StudyRoomPackageCatalogVenueAreaDTO.class)
public class StudyRoomPackageCatalogVenueAreaVO {

    /**
     * 座位区域 ID
     */
    private Long areaId;

    /**
     * 座位区域名称
     */
    private String areaName;
}
