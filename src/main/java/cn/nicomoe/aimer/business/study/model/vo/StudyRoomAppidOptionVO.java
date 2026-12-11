package cn.nicomoe.aimer.business.study.model.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 小程序 appid 下拉选项。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class StudyRoomAppidOptionVO {

    /**
     * appid，保存时作为 appid 提交
     */
    private String value;

    /**
     * 小程序名称（展示用）
     */
    private String label;
}
