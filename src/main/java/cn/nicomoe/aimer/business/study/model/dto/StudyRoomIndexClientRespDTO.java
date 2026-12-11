package cn.nicomoe.aimer.business.study.model.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.List;

/**
 * 签到 / 学习首页（{@code /mp/study/index}）。 {@link #userSignInfoList} 是在座签到（{@link #userSignInfoNum} 等于其长度）；累计签到次数取自 {@code /mp/user/index} 的 {@code signTotalNum}。小程序没有独立的签到明细接口。
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class StudyRoomIndexClientRespDTO {

    /**
     * 是否有门店：1 有
     */
    private Integer hasVenue;

    /**
     * 是否在座：1 在座
     */
    private Integer hasSeat;

    /**
     * 是否有可用套餐：1 有
     */
    private Integer hasUserPackage;

    /**
     * 是否可换座：1 可以
     */
    private Integer canChangeSeat;

    /**
     * 是否可签第二个座位：1 可以
     */
    private Integer canSignAnother;

    /**
     * 当前签到ID
     */
    private Long userSignId;

    /**
     * 当前签到信息（无座时为 null）
     */
    private StudyRoomUserSignClientRespDTO userSign;

    /**
     * 在座签到信息列表（同一账号可同时签多个座位）
     */
    private List<StudyRoomUserSignClientRespDTO> userSignInfoList;

    /**
     * 当前在座签到条数（与 {@link #userSignInfoList} 对应，实测等于列表长度，不是累计签到次数）
     */
    private Integer userSignInfoNum;

    /**
     * 预约记录数
     */
    private Integer userReserveInfoNum;

    /**
     * 疑似注册/入馆天数（实测与注册时间至今的天数一致，并非实际学习天数）
     */
    private Integer studyDays;

    /**
     * 签到入座扣费的套餐
     */
    private StudyRoomUserPackageClientRespDTO signInUserPackage;

    /**
     * 当前座位
     */
    private StudyRoomSeatClientRespDTO seatCurrent;

    /**
     * 最近门店
     */
    private StudyRoomVenueClientRespDTO venueNearest;

    /**
     * 附近门店列表
     */
    private List<StudyRoomVenueClientRespDTO> venueNearestList;

    /**
     * 下一笔预约提示
     */
    private NextReserveRespDTO nextReserveInfo;

    /**
     * 背景图
     */
    private String studyBackImg;

    /**
     * 签到按钮文案
     */
    private String buttonTextOfSignIn;

    /**
     * 签退按钮文案
     */
    private String buttonTextOfSignOut;

    /**
     * 换座按钮文案
     */
    private String buttonTextOfChangeSeat;

    /**
     * 选套餐按钮文案
     */
    private String buttonTextOfSelectPackage;

    /**
     * 开灯按钮文案
     */
    private String buttonTextOfLight;

    /**
     * 开门按钮文案
     */
    private String buttonTextOfGuard;

    /**
     * 储物柜按钮文案
     */
    private String buttonTextOfCabinet;

    /**
     * 签到流程说明
     */
    private String configStudyIndexText;

    /**
     * 无门店提示
     */
    private String configStudyNoVenueText;

    /**
     * 未签到时提示
     */
    private String descNoSignIn;

    /**
     * 未签退时提示
     */
    private String descNoSignOut;

    /**
     * 未选套餐时提示
     */
    private String descNoPackageSelect;

    /**
     * 不可换座时提示
     */
    private String descNoChangeSeat;

    /**
     * 不可再签一个座位时提示
     */
    private String descNoSignAnother;

    /**
     * 扫码签到开关（字符串 true/false）
     */
    private String qrCodeNeedSignIn;

    /**
     * 扫码签退开关（字符串 true/false）
     */
    private String qrCodeNeedSignOut;

    /**
     * 是否展示最长学习时长
     */
    @JsonProperty(value = "showMaxStudyTime")
    private Boolean showMaxStudyTimeFlag;

    /**
     * 是否展示「再签一座」按钮（字符串 true/false）
     */
    private String signAnotherBtn;

    /**
     * 是否展示 WiFi 连接按钮（字符串 true/false）
     */
    private String wifiConnBtn;

    /**
     * 储物柜是否在线（字符串 true/false）
     */
    private String cabinetOnline;

    /**
     * 门禁是否在线（字符串 true/false）
     */
    private String guardOnline;

    /**
     * 座位通电是否在线（字符串 true/false）
     */
    private String lightOnline;

    /**
     * 签到卡片内的下一笔预约
     */
    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class NextReserveRespDTO {

        /**
         * 提示文案
         */
        private String reserveDesc;

        /**
         * 预约日期
         */
        private String reserveDateStr;

        /**
         * 预约时段
         */
        private String reserveTimeStr;
    }
}
