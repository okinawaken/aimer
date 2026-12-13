package cn.nicomoe.aimer.business.study.service.impl;

import cn.hutool.core.util.StrUtil;
import cn.nicomoe.aimer.business.study.constant.StudyRoomCacheConstants;
import cn.nicomoe.aimer.business.study.filter.FilterResultDTO;
import cn.nicomoe.aimer.business.study.filter.autosignout.StudyRoomAutoSignOutFilterChain;
import cn.nicomoe.aimer.business.study.model.context.StudyRoomAutoSignOutContext;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomIndexClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomSignOutClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomVenueClientRespDTO;
import cn.nicomoe.aimer.business.study.model.event.StudyRoomBarkNotifyEvent;
import cn.nicomoe.aimer.business.study.service.StudyRoomAutoSignOutExecutorService;
import cn.nicomoe.aimer.business.study.service.client.StudyRoomSignV2ClientService;
import cn.nicomoe.aimer.util.GsonUtils;
import cn.nicomoe.aimer.util.RedisLockUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

/**
 * 按过滤器链给出的会话逐条签退；单条失败不影响其余记录。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class StudyRoomAutoSignOutExecutorServiceImpl implements StudyRoomAutoSignOutExecutorService {

    private final StudyRoomSignV2ClientService signV2ClientService;
    private final StudyRoomAutoSignOutFilterChain filterChain;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    public void execute(Long userId) {
        String lockKey = StudyRoomCacheConstants.Lock.autoSignOutExecute(userId);
        if (!RedisLockUtils.Locks.tryLockWithWatchdog(lockKey)) {
            log.error("自动签退正在执行中，加锁失败，忽略，userId={}", userId);
            return;
        }

        StudyRoomAutoSignOutContext context = new StudyRoomAutoSignOutContext(userId);

        try {
            FilterResultDTO<?> filterResultDTO = filterChain.doFilter(context);
            if (!filterResultDTO.isSuccess()) {
                log.info("自动签退执行被过滤，userId={}，context={}，过滤原因={}", userId, GsonUtils.toJson(context), filterResultDTO.getErrorMsg());
                return;
            }

            StudyRoomVenueClientRespDTO venueClientRespDTO = context.getVenueClientRespDTO();
            StudyRoomIndexClientRespDTO indexClientRespDTO = context.getIndexClientRespDTO();

            StudyRoomSignOutClientReqDTO reqDTO = new StudyRoomSignOutClientReqDTO();
            reqDTO.setQrCode("签到专用码");
            reqDTO.setCurrentLng(venueClientRespDTO.getVenueLng());
            reqDTO.setCurrentLat(venueClientRespDTO.getVenueLat());
            reqDTO.setSettleUserPackageId(indexClientRespDTO.getSignInUserPackage().getSignInUserPackageId());
            reqDTO.setUserSignId(indexClientRespDTO.getUserSignId());
            signV2ClientService.studySignOut(userId, reqDTO);
            eventPublisher.publishEvent(new StudyRoomBarkNotifyEvent(userId, "自动签退成功", StrUtil.format("门店：{}", venueClientRespDTO.getVenueName())));
        } catch (Exception e) {
            log.error("自动签退执行失败，userId={}，context={}", userId, GsonUtils.toJson(context), e);
            eventPublisher.publishEvent(new StudyRoomBarkNotifyEvent(userId, "自动签退失败", e.getMessage()));
        } finally {
            RedisLockUtils.Locks.unlock(lockKey);
        }
    }
}
