package cn.nicomoe.aimer.business.study.model.query;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 自习室下单确认记录查询条件
 */
@Data
public class StudyRoomOrderConfirmRecordQuery implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 系统用户 ID
     */
    private Long userId;

    /**
     * 小程序用户名称（模糊匹配）
     */
    private String userName;

    /**
     * 小程序用户昵称（模糊匹配）
     */
    private String nickname;

    /**
     * 小程序用户手机号（模糊匹配）
     */
    private String mobile;

    /**
     * 套餐 ID
     */
    private Long packageId;

    /**
     * 套餐类型编码集合。同一展示名称可能对应多个历史编码（如 1 / 5 都叫「小时」），允许一次筛选多个
     */
    private List<Integer> packageType;

    /**
     * 套餐名称（模糊匹配）
     */
    private String packageName;

    /**
     * 下单状态：0 成功，1 失败
     */
    private Integer status;

}
