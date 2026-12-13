package cn.nicomoe.aimer.business.study.model.query;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 自习室门店记录查询条件
 */
@Data
public class StudyRoomVenueCatalogQuery implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 门店 ID
     */
    private Long venueId;

    /**
     * 门店名称（模糊匹配）
     */
    private String venueName;

    /**
     * 门店地址（模糊匹配）
     */
    private String venueAddress;
}
