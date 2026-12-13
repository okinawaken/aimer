package cn.nicomoe.aimer.business.study.service.impl;

import cn.hutool.core.util.StrUtil;
import cn.nicomoe.aimer.business.study.enums.StudyRoomAutoSignInEnableEnum;
import cn.nicomoe.aimer.business.study.enums.StudyRoomAutoSignOutEnableEnum;
import cn.nicomoe.aimer.business.study.model.bo.StudyRoomUserConfigBO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserConfigDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserDetailClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserSettingReqDTO;
import cn.nicomoe.aimer.business.study.model.entity.StudyRoomUserSettingDO;
import cn.nicomoe.aimer.business.study.repository.StudyRoomUserSettingRepository;
import cn.nicomoe.aimer.business.study.service.StudyRoomUserSettingService;
import cn.nicomoe.aimer.business.study.service.client.StudyRoomUserV3ClientService;
import cn.nicomoe.aimer.util.CheckUtils;
import cn.nicomoe.aimer.util.GsonUtils;
import cn.nicomoe.aimer.util.MapstructUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalTime;
import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class StudyRoomUserSettingServiceImpl implements StudyRoomUserSettingService {

    private final StudyRoomUserSettingRepository settingRepository;
    private final StudyRoomUserV3ClientService userV3ClientService;

    @Override
    public StudyRoomUserConfigDTO get(Long userId) {
        StudyRoomUserSettingDO settingDO = settingRepository.findByUserId(userId);
        StudyRoomUserConfigDTO userConfigDTO = new StudyRoomUserConfigDTO();
        if (Objects.isNull(settingDO)) {
            userConfigDTO.setUserId(userId);
            userConfigDTO.setAppid(StrUtil.EMPTY);
            userConfigDTO.setToken(StrUtil.EMPTY);
            userConfigDTO.setConfig(this.defaultConfig());
            return userConfigDTO;
        }
        userConfigDTO.setUserId(userId);
        userConfigDTO.setAppid(settingDO.getAppid());
        userConfigDTO.setToken(settingDO.getToken());
        userConfigDTO.setConfig(GsonUtils.fromJson(settingDO.getConfigJson(), StudyRoomUserConfigBO.class));
        return userConfigDTO;
    }

    @Override
    public List<StudyRoomUserConfigDTO> listAllConfigs() {
        return settingRepository.findAll().stream()
                .map(settingDO -> {
                    StudyRoomUserConfigDTO userConfigDTO = new StudyRoomUserConfigDTO();
                    userConfigDTO.setUserId(settingDO.getUserId());
                    userConfigDTO.setAppid(settingDO.getAppid());
                    userConfigDTO.setToken(settingDO.getToken());
                    userConfigDTO.setConfig(GsonUtils.fromJson(settingDO.getConfigJson(), StudyRoomUserConfigBO.class));
                    return userConfigDTO;
                })
                .toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long userId, StudyRoomUserSettingReqDTO req) {
        StudyRoomUserDetailClientRespDTO userDetail = userV3ClientService.userDetail(req.getToken());
        CheckUtils.throwIfNull(userDetail, "小程序 token 无效或已过期");

        StudyRoomUserConfigBO configBO = MapstructUtils.convert(req.getConfig(), StudyRoomUserConfigBO.class);

        StudyRoomUserSettingDO existDO = settingRepository.findByUserId(userId);
        if (Objects.isNull(existDO)) {
            StudyRoomUserSettingDO settingDO = new StudyRoomUserSettingDO();
            settingDO.setUserId(userId);
            settingDO.setAppid(req.getAppid());
            settingDO.setToken(req.getToken());
            settingDO.setConfigJson(GsonUtils.toJson(configBO));
            settingRepository.save(settingDO);
        } else {
            existDO.setUserId(userId);
            existDO.setAppid(req.getAppid());
            existDO.setToken(req.getToken());
            existDO.setConfigJson(GsonUtils.toJson(configBO));
            settingRepository.save(existDO);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateTokenAndAppid(Long userId, String token, String appid) {
        StudyRoomUserSettingDO existDO = settingRepository.findByUserId(userId);
        if (Objects.isNull(existDO)) {
            StudyRoomUserSettingDO settingDO = new StudyRoomUserSettingDO();
            settingDO.setUserId(userId);
            settingDO.setAppid(appid);
            settingDO.setToken(token);
            settingDO.setConfigJson(GsonUtils.toJson(this.defaultConfig()));
            settingRepository.save(settingDO);
            return;
        }
        existDO.setAppid(appid);
        existDO.setToken(token);
        settingRepository.save(existDO);
    }

    /**
     * 构建默认用户配置。
     */
    private StudyRoomUserConfigBO defaultConfig() {
        StudyRoomUserConfigBO configBO = new StudyRoomUserConfigBO();
        configBO.setReleaseTime(LocalTime.of(20, 0, 0));
        configBO.setSignInEnable(StudyRoomAutoSignInEnableEnum.DISABLED.getValue());
        configBO.setSignOutEnable(StudyRoomAutoSignOutEnableEnum.DISABLED.getValue());
        return configBO;
    }
}
