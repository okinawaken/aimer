package cn.nicomoe.aimer.business.study.model.vo;

import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyPackageListClientRespDTO;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.util.List;

/**
 * 套餐列表（/mp/buy/package/list，旧版）
 */
@Data
@AutoMapper(target = StudyRoomBuyPackageListClientRespDTO.class)
public class StudyRoomBuyPackageListVO {

    /**
     * 按区域分组的套餐
     */
    private List<StudyRoomVenueCatalogAreaPackageVO> venueAreaList;
}
