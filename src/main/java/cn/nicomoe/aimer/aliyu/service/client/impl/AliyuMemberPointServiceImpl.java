package cn.nicomoe.aimer.aliyu.service.client.impl;

import cn.nicomoe.aimer.aliyu.client.http.v1.AliyuMemberPointClient;
import cn.nicomoe.aimer.aliyu.model.dto.AliyuClientResult;
import cn.nicomoe.aimer.aliyu.model.dto.AliyuUserInfoRespDTO;
import cn.nicomoe.aimer.aliyu.model.dto.DynamicQrCodeRespDTO;
import cn.nicomoe.aimer.aliyu.model.dto.GrowthValueDetailRespDTO;
import cn.nicomoe.aimer.aliyu.model.dto.GrowthValueTierRespDTO;
import cn.nicomoe.aimer.aliyu.model.dto.MemberHomePageRespDTO;
import cn.nicomoe.aimer.aliyu.model.dto.MemberInfoRespDTO;
import cn.nicomoe.aimer.aliyu.model.dto.MemberPointBatchQuerySubscribedReqDTO;
import cn.nicomoe.aimer.aliyu.model.dto.MemberPointBatchQuerySubscribedRespDTO;
import cn.nicomoe.aimer.aliyu.model.dto.MemberPointBatchSubscribeReqDTO;
import cn.nicomoe.aimer.aliyu.model.dto.MemberPointDeregisterUserReqDTO;
import cn.nicomoe.aimer.aliyu.model.dto.MemberPointDeregisterUserRespDTO;
import cn.nicomoe.aimer.aliyu.model.dto.MemberPointGrowthValueDetailReqDTO;
import cn.nicomoe.aimer.aliyu.model.dto.MemberPointModifyUserReqDTO;
import cn.nicomoe.aimer.aliyu.model.dto.MemberPointPointsDetailReqDTO;
import cn.nicomoe.aimer.aliyu.model.dto.MemberPointTaskCheckStatusReqDTO;
import cn.nicomoe.aimer.aliyu.model.dto.MemberPointTaskCheckStatusRespDTO;
import cn.nicomoe.aimer.aliyu.model.dto.MemberPointTaskClaimReqDTO;
import cn.nicomoe.aimer.aliyu.model.dto.MemberPointTaskClaimRespDTO;
import cn.nicomoe.aimer.aliyu.model.dto.MemberPointTaskListReqDTO;
import cn.nicomoe.aimer.aliyu.model.dto.MemberPointTaskReportReqDTO;
import cn.nicomoe.aimer.aliyu.model.dto.MemberPointTaskReportRespDTO;
import cn.nicomoe.aimer.aliyu.model.dto.PointsDetailRespDTO;
import cn.nicomoe.aimer.aliyu.model.dto.PointsRuleRespDTO;
import cn.nicomoe.aimer.aliyu.model.dto.TaskListRespDTO;
import cn.nicomoe.aimer.aliyu.service.client.AliyuMemberPointService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

/**
 * 阿里鱼会员 / 积分域服务实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AliyuMemberPointServiceImpl implements AliyuMemberPointService {

    private final AliyuMemberPointClient memberPointClient;

    @Override
    public AliyuUserInfoRespDTO userInfo() {
        try {
            AliyuClientResult<AliyuUserInfoRespDTO> result = memberPointClient.userInfo();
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
    public MemberInfoRespDTO getMemberInfo() {
        try {
            AliyuClientResult<MemberInfoRespDTO> result = memberPointClient.getMemberInfo();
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
    public MemberHomePageRespDTO getMemberHomePageInfo() {
        try {
            AliyuClientResult<MemberHomePageRespDTO> result = memberPointClient.getMemberHomePageInfo();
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
    public Boolean checkMember() {
        try {
            AliyuClientResult<Boolean> result = memberPointClient.checkMember();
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
    public PointsDetailRespDTO getPointsDetail(MemberPointPointsDetailReqDTO query) {
        try {
            AliyuClientResult<PointsDetailRespDTO> result = memberPointClient.getPointsDetail(query);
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
    public List<PointsRuleRespDTO> getPointsRule(String cardType) {
        try {
            AliyuClientResult<List<PointsRuleRespDTO>> result = memberPointClient.getPointsRule(cardType);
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
    public GrowthValueDetailRespDTO getGrowthValueDetail(MemberPointGrowthValueDetailReqDTO query) {
        try {
            AliyuClientResult<GrowthValueDetailRespDTO> result = memberPointClient.getGrowthValueDetail(query);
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
    public GrowthValueTierRespDTO getGrowthValueTierInfo() {
        try {
            AliyuClientResult<GrowthValueTierRespDTO> result = memberPointClient.getGrowthValueTierInfo();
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
    public DynamicQrCodeRespDTO getDynamicQrCode(String cardType) {
        try {
            AliyuClientResult<DynamicQrCodeRespDTO> result = memberPointClient.getDynamicQrCode(cardType);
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
    public Boolean modifyUser(MemberPointModifyUserReqDTO form) {
        try {
            AliyuClientResult<Boolean> result = memberPointClient.modifyUser(form);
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
    public MemberPointDeregisterUserRespDTO deregisterUser(MemberPointDeregisterUserReqDTO form) {
        try {
            AliyuClientResult<MemberPointDeregisterUserRespDTO> result = memberPointClient.deregisterUser(form);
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
    public Boolean batchSubscribe(MemberPointBatchSubscribeReqDTO form) {
        try {
            AliyuClientResult<Boolean> result = memberPointClient.batchSubscribe(form);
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
    public List<MemberPointBatchQuerySubscribedRespDTO> batchQuerySubscribed(MemberPointBatchQuerySubscribedReqDTO form) {
        try {
            AliyuClientResult<List<MemberPointBatchQuerySubscribedRespDTO>> result = memberPointClient.batchQuerySubscribed(form);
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
    public TaskListRespDTO taskList(MemberPointTaskListReqDTO form) {
        try {
            AliyuClientResult<TaskListRespDTO> result = memberPointClient.taskList(form);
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
    public MemberPointTaskCheckStatusRespDTO taskCheckStatus(MemberPointTaskCheckStatusReqDTO form) {
        try {
            AliyuClientResult<MemberPointTaskCheckStatusRespDTO> result = memberPointClient.taskCheckStatus(form);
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
    public MemberPointTaskClaimRespDTO taskClaim(MemberPointTaskClaimReqDTO form) {
        try {
            return memberPointClient.taskClaim(form);
        } catch (Exception e) {
            log.warn("调用上游客户端接口失败", e);
            return null;
        }
    }

    @Override
    public MemberPointTaskReportRespDTO taskReport(MemberPointTaskReportReqDTO form) {
        try {
            return memberPointClient.taskReport(form);
        } catch (Exception e) {
            log.warn("调用上游客户端接口失败", e);
            return null;
        }
    }
}
