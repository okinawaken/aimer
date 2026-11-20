package cn.nicomoe.aimer.aliyu.service.client.impl;

import cn.nicomoe.aimer.aliyu.client.http.v1.AliyuActivityRegisterClient;
import cn.nicomoe.aimer.aliyu.model.dto.ActivityDrawListReqDTO;
import cn.nicomoe.aimer.aliyu.model.dto.ActivityRegisterActListReqDTO;
import cn.nicomoe.aimer.aliyu.model.dto.ActivityRegisterUserReqDTO;
import cn.nicomoe.aimer.aliyu.model.dto.AliyuClientResult;
import cn.nicomoe.aimer.aliyu.model.dto.DrawListRespDTO;
import cn.nicomoe.aimer.aliyu.model.dto.EventRegisterEventRegisterReqDTO;
import cn.nicomoe.aimer.aliyu.model.dto.EventRegisterUpdateSaleRemindReqDTO;
import cn.nicomoe.aimer.aliyu.model.dto.RegisterActDetailRespDTO;
import cn.nicomoe.aimer.aliyu.model.dto.RegisterActListRespDTO;
import cn.nicomoe.aimer.aliyu.service.client.AliyuActivityRegisterService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Objects;

/**
 * 阿里鱼活动报名 / 抽奖域服务实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AliyuActivityRegisterServiceImpl implements AliyuActivityRegisterService {

    private final AliyuActivityRegisterClient activityRegisterClient;

    @Override
    public RegisterActDetailRespDTO registerActDetail(String actId) {
        try {
            AliyuClientResult<RegisterActDetailRespDTO> result = activityRegisterClient.registerActDetail(actId);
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
    public RegisterActListRespDTO registerActList(ActivityRegisterActListReqDTO form) {
        try {
            AliyuClientResult<RegisterActListRespDTO> result = activityRegisterClient.registerActList(form);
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
    public Boolean registerUser(ActivityRegisterUserReqDTO form) {
        try {
            AliyuClientResult<Boolean> result = activityRegisterClient.registerUser(form);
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
    public DrawListRespDTO drawList(ActivityDrawListReqDTO form) {
        try {
            AliyuClientResult<DrawListRespDTO> result = activityRegisterClient.drawList(form);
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
    public Boolean eventRegister(EventRegisterEventRegisterReqDTO form) {
        try {
            AliyuClientResult<Boolean> result = activityRegisterClient.eventRegister(form);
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
    public Boolean updateSaleRemind(EventRegisterUpdateSaleRemindReqDTO form) {
        try {
            AliyuClientResult<Boolean> result = activityRegisterClient.updateSaleRemind(form);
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
