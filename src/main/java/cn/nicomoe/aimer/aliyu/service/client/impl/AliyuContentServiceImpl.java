package cn.nicomoe.aimer.aliyu.service.client.impl;

import cn.nicomoe.aimer.aliyu.client.http.v1.AliyuContentClient;
import cn.nicomoe.aimer.aliyu.model.dto.AliyuClientResult;
import cn.nicomoe.aimer.aliyu.model.dto.BasicSettingRespDTO;
import cn.nicomoe.aimer.aliyu.model.dto.ContentCdnReqDTO;
import cn.nicomoe.aimer.aliyu.model.dto.ContentCdnRespDTO;
import cn.nicomoe.aimer.aliyu.model.dto.ContentHomepageSettingReqDTO;
import cn.nicomoe.aimer.aliyu.model.dto.ContentPageConfigReqDTO;
import cn.nicomoe.aimer.aliyu.model.dto.ContentPageConfigRespDTO;
import cn.nicomoe.aimer.aliyu.model.dto.HomepageSettingRespDTO;
import cn.nicomoe.aimer.aliyu.model.dto.SiteDetailRespDTO;
import cn.nicomoe.aimer.aliyu.service.client.AliyuContentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Objects;

/**
 * 阿里鱼内容 / 首页配置域服务实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AliyuContentServiceImpl implements AliyuContentService {

    private final AliyuContentClient contentClient;

    @Override
    public ContentCdnRespDTO getCdn(ContentCdnReqDTO query) {
        try {
            AliyuClientResult<ContentCdnRespDTO> result = contentClient.getCdn(query);
            if (Objects.isNull(result)) {
                return null;
            }
            return result.getData();
        } catch (Exception e) {
            log.warn("调用上游客户端接口失败", e);
            return null;
        }
    }

    @Override
    public BasicSettingRespDTO getBasicSetting() {
        try {
            AliyuClientResult<BasicSettingRespDTO> result = contentClient.getBasicSetting();
            if (Objects.isNull(result)) {
                return null;
            }
            return result.getData();
        } catch (Exception e) {
            log.warn("调用上游客户端接口失败", e);
            return null;
        }
    }

    @Override
    public HomepageSettingRespDTO getHomepageSetting(ContentHomepageSettingReqDTO query) {
        try {
            AliyuClientResult<HomepageSettingRespDTO> result = contentClient.getHomepageSetting(query);
            if (Objects.isNull(result)) {
                return null;
            }
            return result.getData();
        } catch (Exception e) {
            log.warn("调用上游客户端接口失败", e);
            return null;
        }
    }

    @Override
    public HomepageSettingRespDTO.HomeInformation getInformationDetail(String homeInformationId) {
        try {
            AliyuClientResult<HomepageSettingRespDTO.HomeInformation> result = contentClient.getInformationDetail(homeInformationId);
            if (Objects.isNull(result)) {
                return null;
            }
            return result.getData();
        } catch (Exception e) {
            log.warn("调用上游客户端接口失败", e);
            return null;
        }
    }

    @Override
    public SiteDetailRespDTO getSiteDetail(String siteId) {
        try {
            AliyuClientResult<SiteDetailRespDTO> result = contentClient.getSiteDetail(siteId);
            if (Objects.isNull(result)) {
                return null;
            }
            return result.getData();
        } catch (Exception e) {
            log.warn("调用上游客户端接口失败", e);
            return null;
        }
    }

    @Override
    public ContentPageConfigRespDTO getPageConfig(ContentPageConfigReqDTO query) {
        try {
            AliyuClientResult<ContentPageConfigRespDTO> result = contentClient.getPageConfig(query);
            if (Objects.isNull(result)) {
                return null;
            }
            return result.getData();
        } catch (Exception e) {
            log.warn("调用上游客户端接口失败", e);
            return null;
        }
    }

    @Override
    public String getBackUrl(ContentPageConfigReqDTO query) {
        try {
            AliyuClientResult<String> result = contentClient.getBackUrl(query);
            if (Objects.isNull(result)) {
                return null;
            }
            return result.getData();
        } catch (Exception e) {
            log.warn("调用上游客户端接口失败", e);
            return null;
        }
    }

    @Override
    public String currentTimestamp() {
        try {
            AliyuClientResult<String> result = contentClient.currentTimestamp();
            if (Objects.isNull(result)) {
                return null;
            }
            return result.getData();
        } catch (Exception e) {
            log.warn("调用上游客户端接口失败", e);
            return null;
        }
    }
}
