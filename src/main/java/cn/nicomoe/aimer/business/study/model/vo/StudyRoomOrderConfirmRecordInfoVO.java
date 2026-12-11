package cn.nicomoe.aimer.business.study.model.vo;

import cn.nicomoe.aimer.business.study.model.dto.StudyRoomOrderConfirmRecordInfoDTO;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 自习室下单确认记录响应视图
 */
@Data
@AutoMapper(target = StudyRoomOrderConfirmRecordInfoDTO.class)
public class StudyRoomOrderConfirmRecordInfoVO {

    /**
     * 主键
     */
    private Long id;

    /**
     * 系统用户 ID
     */
    private Long userId;

    /**
     * 小程序用户名称
     */
    private String userName;

    /**
     * 小程序用户昵称
     */
    private String nickname;

    /**
     * 小程序用户手机号
     */
    private String mobile;

    /**
     * 套餐 ID
     */
    private Long packageId;

    /**
     * 套餐类型编码，见 {@link cn.nicomoe.aimer.business.study.enums.StudyRoomPackageTypeEnum}
     */
    private Integer packageType;

    /**
     * 套餐名称
     */
    private String packageName;

    /**
     * 购买数量
     */
    private Integer purchaseNum;

    /**
     * 完整下单请求 JSON，对应 {@link cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyV2PackageConfirmClientReqDTO}
     */
    private String requestJson;

    /**
     * 下单返回 JSON，对应 {@link cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyOrderClientRespDTO}，失败时为空
     */
    private String responseJson;

    /**
     * 失败原因，成功时为空
     */
    private String errorMessage;

    /**
     * 下单状态：0 成功，1 失败
     */
    private Integer status;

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
