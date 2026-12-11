package cn.nicomoe.aimer.business.study.model.vo;

import lombok.Data;

/**
 * 高德地图 JS API 配置响应视图
 */
@Data
public class StudyRoomVenueAmapConfigVO {

    /**
     * 是否已配置地图 Key
     */
    private Boolean enabled;

    /**
     * JS API Key
     */
    private String webKey;

    /**
     * JS API 安全密钥
     */
    private String securityCode;
}
