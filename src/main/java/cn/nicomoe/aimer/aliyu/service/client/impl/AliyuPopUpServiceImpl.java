package cn.nicomoe.aimer.aliyu.service.client.impl;

import cn.nicomoe.aimer.aliyu.client.http.v1.AliyuPopUpClient;
import cn.nicomoe.aimer.aliyu.model.dto.AliyuClientResult;
import cn.nicomoe.aimer.aliyu.model.dto.AliyuPopUpQueryReqDTO;
import cn.nicomoe.aimer.aliyu.model.dto.AliyuPopUpQueryRespDTO;
import cn.nicomoe.aimer.aliyu.model.dto.AliyuPopUpRecordReqDTO;
import cn.nicomoe.aimer.aliyu.service.client.AliyuPopUpService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Objects;

/**
 * 阿里鱼弹窗营销域服务实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AliyuPopUpServiceImpl implements AliyuPopUpService {

    private final AliyuPopUpClient popUpClient;

    @Override
    public AliyuPopUpQueryRespDTO query(AliyuPopUpQueryReqDTO form) {
        try {
            AliyuClientResult<AliyuPopUpQueryRespDTO> result = popUpClient.query(form);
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
    public void record(AliyuPopUpRecordReqDTO form) {
        try {
            popUpClient.record(form);
        } catch (Exception e) {
            log.warn("调用上游客户端接口失败", e);
        }
    }
}
