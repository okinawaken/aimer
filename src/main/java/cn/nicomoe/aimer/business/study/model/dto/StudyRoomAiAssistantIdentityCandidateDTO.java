package cn.nicomoe.aimer.business.study.model.dto;

import lombok.Data;

/**
 * 身份搜索候选项。
 */
@Data
public class StudyRoomAiAssistantIdentityCandidateDTO {

    /**
     * 凭证记录主键
     */
    private Long tokenRecordId;

    /**
     * 自习室用户名
     */
    private String userName;

    /**
     * 自习室昵称
     */
    private String nickname;

    /**
     * 手机号
     */
    private String mobile;
}
