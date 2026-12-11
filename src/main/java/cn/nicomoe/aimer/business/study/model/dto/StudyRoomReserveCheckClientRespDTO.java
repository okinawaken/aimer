package cn.nicomoe.aimer.business.study.model.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.util.List;

/**
 * 可预约校验结果（/mp/reserve/check）
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class StudyRoomReserveCheckClientRespDTO {

    /**
     * 当前用户可用于预约的套餐列表
     */
    private List<StudyRoomUserPackageClientRespDTO> canReservePackageList;

    /**
     * 预约状态：0 可预约 1 不可预约 2 需购买套餐
     */
    private Integer reserveState;

    /**
     * 预约状态说明
     */
    private String reserveStateMsg;
}
