package cn.nicomoe.aimer.business.study.model.vo;

import cn.nicomoe.aimer.business.study.model.dto.StudyRoomVenueCatalogAreaPackageClientRespDTO;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.util.List;

/**
 * 按区域分组的套餐（/mp/buy/package/list）
 */
@Data
@AutoMapper(target = StudyRoomVenueCatalogAreaPackageClientRespDTO.class)
public class StudyRoomVenueCatalogAreaPackageVO {

    /**
     * 区域名称
     */
    private String areaName;

    /**
     * 区域图片
     */
    private String areaImgUrl;

    /**
     * 套餐列表
     */
    private List<StudyRoomPackageItemVO> packageList;
}
