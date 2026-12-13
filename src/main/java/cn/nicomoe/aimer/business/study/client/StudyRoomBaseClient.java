package cn.nicomoe.aimer.business.study.client;

import cn.nicomoe.aimer.business.study.client.interceptor.StudyRoomRequestInterceptor;
import cn.nicomoe.aimer.business.study.client.interceptor.StudyRoomResponseInterceptor;
import cn.nicomoe.aimer.business.study.constant.StudyRoomApiConstants;
import com.dtflys.forest.annotation.BaseRequest;

/**
 * 自习室小程序接口的公共请求配置
 */
@BaseRequest(baseURL = StudyRoomApiConstants.Gateway.BASE_URL, contentType = "application/json", connectTimeout = 5000, readTimeout = 5000, interceptor = {StudyRoomRequestInterceptor.class, StudyRoomResponseInterceptor.class})
public interface StudyRoomBaseClient {
}
