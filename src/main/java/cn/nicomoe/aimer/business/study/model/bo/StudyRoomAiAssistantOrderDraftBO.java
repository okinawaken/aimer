package cn.nicomoe.aimer.business.study.model.bo;

import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAiAssistantOrderDraftCardDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyV2PackageConfirmClientReqDTO;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 订单草稿的服务端存储结构（Redis JSON）。
 */
@Data
@AutoMapper(target = StudyRoomAiAssistantOrderDraftCardDTO.class)
@AutoMapper(target = StudyRoomBuyV2PackageConfirmClientReqDTO.class)
public class StudyRoomAiAssistantOrderDraftBO {

    /**
     * 草稿 ID
     */
    private String draftId;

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
     * 创建草稿时的执行身份指纹（token 与 appid 的哈希），执行身份变化后草稿失效
     */
    private String fingerprint;
}
