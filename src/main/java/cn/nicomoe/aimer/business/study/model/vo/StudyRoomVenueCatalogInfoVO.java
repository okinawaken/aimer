package cn.nicomoe.aimer.business.study.model.vo;

import cn.nicomoe.aimer.business.study.model.dto.StudyRoomVenueCatalogInfoDTO;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 自习室门店记录响应视图
 */
@Data
@AutoMapper(target = StudyRoomVenueCatalogInfoDTO.class)
public class StudyRoomVenueCatalogInfoVO {

    /**
     * 主键
     */
    private Long id;

    /**
     * 门店 ID
     */
    private Long venueId;

    /**
     * 门店名称
     */
    private String venueName;

    /**
     * 门店地址
     */
    private String venueAddress;

    /**
     * 纬度
     */
    private Double venueLat;

    /**
     * 经度
     */
    private Double venueLng;

    /**
     * 创建时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updateTime;
}
