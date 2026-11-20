package cn.nicomoe.aimer.study.model.vo;

import cn.nicomoe.aimer.study.model.dto.StudyRoomPackageVenueDTO;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.util.List;

/**
 * 自习室套餐门店响应视图（门店筛选项 / 套餐可用门店）。 门店库记录使用 {@link #venueId}；上游实时套餐详情使用 {@link #id}，并额外返回地址、距离与可用区域，前端据此展示与筛选门店。
 */
@Data
@AutoMapper(target = StudyRoomPackageVenueDTO.class)
public class StudyRoomPackageVenueVO {

    /**
     * 门店 ID（上游实时套餐详情返回）
     */
    private Long id;

    /**
     * 门店 ID（套餐库门店关系记录返回）
     */
    private Long venueId;

    /**
     * 门店名称
     */
    private String venueName;

    /**
     * 门店地址（上游实时套餐详情返回）
     */
    private String venueAddress;

    /**
     * 距离（km，上游实时套餐详情返回）
     */
    private Double distance;

    /**
     * 可用区域（上游实时套餐详情返回）
     */
    private List<StudyRoomPackageAreaVO> venueAreaList;

    /**
     * 覆盖该门店的套餐数量（可选，实时门店列表未返回时为空）
     */
    private Integer packageCount;
}
