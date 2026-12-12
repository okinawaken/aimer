package cn.nicomoe.aimer.business.study.model.bo;

import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAiAssistantOrderDraftCardDTO;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 订单草稿的服务端存储结构（Redis JSON），不包含裸 token，只保存身份指纹。
 */
@Data
@AutoMapper(target = StudyRoomAiAssistantOrderDraftCardDTO.class)
public class StudyRoomAiAssistantOrderDraftBO {

    /**
     * 后台用户 ID
     */
    private Long userId;

    /**
     * 草稿 ID
     */
    private String draftId;

    /**
     * 一次性确认令牌
     */
    private String confirmToken;

    /**
     * 会话 ID，可为空
     */
    private Long chatId;

    /**
     * 套餐 ID
     */
    private Long packageId;

    /**
     * 套餐名称
     */
    private String packageName;

    /**
     * 套餐类型编码
     */
    private Integer packageType;

    /**
     * 门店 ID
     */
    private Long venueId;

    /**
     * 门店名称
     */
    private String venueName;

    /**
     * 购买数量
     */
    private Integer purchaseNum;

    /**
     * 单价（元）
     */
    private BigDecimal unitPrice;

    /**
     * 合计金额（元）
     */
    private BigDecimal totalPrice;

    /**
     * 执行身份名称
     */
    private String identityName;

    /**
     * 执行身份手机号
     */
    private String identityMobile;

    /**
     * 执行身份 token
     */
    private String identityFingerprint;

    /**
     * 执行身份绑定的小程序 appid
     */
    private String identityAppid;

    /**
     * 数量被限购调整时的提示
     */
    private String quantityNote;
}
