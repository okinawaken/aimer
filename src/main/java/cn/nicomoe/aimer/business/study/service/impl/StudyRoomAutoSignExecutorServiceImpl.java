package cn.nicomoe.aimer.business.study.service.impl;

import cn.hutool.core.util.StrUtil;
import cn.nicomoe.aimer.business.study.constant.StudyRoomCacheConstants;
import cn.nicomoe.aimer.business.study.filter.FilterResultDTO;
import cn.nicomoe.aimer.business.study.filter.autosign.StudyRoomAutoSignFilterChain;
import cn.nicomoe.aimer.business.study.model.context.StudyRoomAutoSignContext;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomSignSeatListClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomSignSeatQueryClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserPackageClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserReserveClientRespDTO;
import cn.nicomoe.aimer.business.study.model.event.StudyRoomBarkNotifyEvent;
import cn.nicomoe.aimer.business.study.service.StudyRoomAutoSignExecutorService;
import cn.nicomoe.aimer.business.study.service.client.StudyRoomSignV2ClientService;
import cn.nicomoe.aimer.util.CheckUtils;
import cn.nicomoe.aimer.util.GsonUtils;
import cn.nicomoe.aimer.util.RedisLockUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class StudyRoomAutoSignExecutorServiceImpl implements StudyRoomAutoSignExecutorService {

    private final StudyRoomSignV2ClientService signV2ClientService;
    private final StudyRoomAutoSignFilterChain filterChain;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    public void execute(Long userId) {
        String lockKey = StudyRoomCacheConstants.Lock.autoSignExecute(userId);
        if (!RedisLockUtils.Locks.tryLockWithWatchdog(lockKey)) {
            log.error("自动签到正在执行中，加锁失败，忽略，userId={}", userId);
            return;
        }

        StudyRoomAutoSignContext context = new StudyRoomAutoSignContext(userId);

        try {
            FilterResultDTO<?> filterResultDTO = filterChain.doFilter(context);
            if (!filterResultDTO.isSuccess()) {
                log.info("自动签到执行被过滤，userId={}，context={}，过滤原因={}", userId, GsonUtils.toJson(context), filterResultDTO.getErrorMsg());
                return;
            }

            StudyRoomUserReserveClientRespDTO reserveRespDTO = context.getReserveClientRespDTO();
            StudyRoomUserPackageClientRespDTO userPackageRespDTO = context.getUserPackageClientRespDTO();

            StudyRoomSignSeatQueryClientReqDTO reqDTO = new StudyRoomSignSeatQueryClientReqDTO();
            reqDTO.setQrCode(StrUtil.EMPTY);
            reqDTO.setVenueId(reserveRespDTO.getVenueId());
            reqDTO.setSignInUserPackageId(userPackageRespDTO.getSignInUserPackageId());
            reqDTO.setSignAnotherFlag(0);
            StudyRoomSignSeatListClientRespDTO seatListRespDTO = signV2ClientService.studySeatList(userId, reqDTO);
            CheckUtils.throwIf(Objects.isNull(seatListRespDTO) || !seatListRespDTO.isSignInSuccess(), "上游未完成签到");
            eventPublisher.publishEvent(new StudyRoomBarkNotifyEvent(userId, "自动签到成功", StrUtil.format("门店：{}\n座位：{}", reserveRespDTO.getVenueName(), reserveRespDTO.getSeatNumber())));
        } catch (Exception e) {
            log.error("自动签到执行失败，userId={}，context={}", userId, GsonUtils.toJson(context), e);
            eventPublisher.publishEvent(new StudyRoomBarkNotifyEvent(userId, "自动签到失败", e.getMessage()));
        } finally {
            RedisLockUtils.Locks.unlock(lockKey);
        }
    }
}
