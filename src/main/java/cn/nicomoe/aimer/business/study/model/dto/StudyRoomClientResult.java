package cn.nicomoe.aimer.business.study.model.dto;

import cn.hutool.core.util.StrUtil;
import cn.nicomoe.aimer.business.study.constant.StudyRoomApiConstants;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

/**
 * 小程序统一响应体： <pre> {"code":"200","content":"","data":{...},"subData":null} {"code":"SV00000","content":"您还未签到入座!","data":null,"subData":null} </pre>
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class StudyRoomClientResult<T> {

    /**
     * 业务码，"200" 表示成功
     */
    private String code;

    /**
     * 提示文案，失败时展示给用户
     */
    private String content;

    /**
     * 业务数据
     */
    private T data;

    /**
     * 子数据（部分接口返回）
     */
    private Object subData;

    /**
     * 构造业务成功响应：{@code code="200"}、{@code content=""}。
     */
    public static <T> StudyRoomClientResult<T> ok(T data) {
        StudyRoomClientResult<T> result = new StudyRoomClientResult<>();
        result.setCode(StudyRoomApiConstants.ApiCode.SUCCESS_CODE);
        result.setContent(StrUtil.EMPTY);
        result.setData(data);
        return result;
    }
}
