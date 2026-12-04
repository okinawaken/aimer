package cn.nicomoe.aimer.study.model.vo;

import cn.nicomoe.aimer.study.model.dto.StudyRoomTokenRecordInfoDTO;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import lombok.ToString;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 自习室 Token 记录响应视图（记录行 + 已购套餐列表）。
 */
@Data
@AutoMapper(target = StudyRoomTokenRecordInfoDTO.class)
public class StudyRoomTokenRecordInfoVO {

    /**
     * 主键
     */
    private Long id;

    /**
     * 自习室用户 ID
     */
    private Long userId;

    /**
     * 用户名
     */
    private String userName;

    /**
     * 昵称
     */
    private String nickname;

    /**
     * 手机号
     */
    private String mobile;

    /**
     * 小程序 Token（JWT），属于凭据，禁止输出到日志
     */
    @ToString.Exclude
    private String token;

    /**
     * 用户已购套餐列表
     */
    private List<StudyRoomUserPackageItemVO> packageList;

    /**
     * 用户最近的签到记录（仅详情查询时返回）
     */
    private List<StudyRoomUserSignVO> signList;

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
