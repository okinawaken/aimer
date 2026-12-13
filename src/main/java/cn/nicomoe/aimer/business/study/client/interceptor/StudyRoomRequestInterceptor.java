package cn.nicomoe.aimer.business.study.client.interceptor;

import cn.hutool.core.convert.Convert;
import cn.hutool.core.util.StrUtil;
import cn.nicomoe.aimer.business.study.constant.StudyRoomApiConstants;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserConfigDTO;
import cn.nicomoe.aimer.business.study.service.StudyRoomUserSettingService;
import com.dtflys.forest.http.ForestRequest;
import com.dtflys.forest.interceptor.ForestInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import xyz.erupt.upms.service.EruptUserService;

import java.util.Objects;

/**
 * 小程序鉴权拦截器
 */
@Component
@RequiredArgsConstructor
public class StudyRoomRequestInterceptor implements ForestInterceptor {

    private final EruptUserService userService;
    private final StudyRoomUserSettingService settingService;

    @Override
    public boolean beforeExecute(ForestRequest request) {
        StudyRoomUserConfigDTO userConfigDTO = this.resolveUserConfig(request);

        String appid = request.getHeaderValue(StudyRoomApiConstants.Header.HEADER_APPID);
        if (StrUtil.isEmpty(appid)) {
            request.addHeader(StudyRoomApiConstants.Header.HEADER_APPID, userConfigDTO.getAppid());
        }
        String token = request.getHeaderValue(StudyRoomApiConstants.Header.HEADER_TOKEN);
        if (StrUtil.isEmpty(token)) {
            request.addHeader(StudyRoomApiConstants.Header.HEADER_TOKEN, userConfigDTO.getToken());
        }
        return true;
    }

    private StudyRoomUserConfigDTO resolveUserConfig(ForestRequest<?> request) {
        Long userId = Convert.toLong(request.getVariableValue(StudyRoomApiConstants.Variable.SYS_USER_ID));
        if (Objects.isNull(userId)) {
            userId = userService.getCurrentUid();
        }
        return settingService.get(userId);
    }
}
