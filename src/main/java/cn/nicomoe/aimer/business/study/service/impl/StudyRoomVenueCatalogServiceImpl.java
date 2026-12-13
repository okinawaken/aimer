package cn.nicomoe.aimer.business.study.service.impl;

import cn.hutool.core.convert.Convert;
import cn.hutool.core.util.StrUtil;
import cn.nicomoe.aimer.business.study.constant.StudyRoomCacheConstants;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomVenueCatalogBatchReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomVenueCatalogInfoDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomVenueCatalogMapDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomVenueClientRespDTO;
import cn.nicomoe.aimer.business.study.model.entity.StudyRoomVenueCatalogDO;
import cn.nicomoe.aimer.business.study.model.query.StudyRoomVenueCatalogQuery;
import cn.nicomoe.aimer.business.study.repository.StudyRoomVenueCatalogRepository;
import cn.nicomoe.aimer.business.study.service.StudyRoomVenueCatalogService;
import cn.nicomoe.aimer.business.study.service.client.StudyRoomVenueV2ClientService;
import cn.nicomoe.aimer.model.dto.PageResultDTO;
import cn.nicomoe.aimer.util.GsonUtils;
import cn.nicomoe.aimer.util.MapstructUtils;
import cn.nicomoe.aimer.util.RedisLockUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.task.TaskExecutor;
import org.springframework.stereotype.Service;
import xyz.erupt.core.view.Page;
import xyz.erupt.core.view.SimplePage;
import xyz.erupt.jpa.dao.EruptDao;

import java.util.List;
import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class StudyRoomVenueCatalogServiceImpl implements StudyRoomVenueCatalogService {

    private final EruptDao eruptDao;
    private final TaskExecutor taskExecutor;
    private final StudyRoomVenueCatalogRepository venueCatalogRepository;
    private final StudyRoomVenueV2ClientService venueV2ClientService;

    @Override
    public PageResultDTO<StudyRoomVenueCatalogInfoDTO> page(Page page, StudyRoomVenueCatalogQuery query) {
        SimplePage<StudyRoomVenueCatalogDO> venueCatalogPage = eruptDao.lambdaQuery(StudyRoomVenueCatalogDO.class)
                .eq(Objects.nonNull(query.getVenueId()), StudyRoomVenueCatalogDO::getVenueId, query.getVenueId())
                .like(StrUtil.isNotEmpty(query.getVenueName()), StudyRoomVenueCatalogDO::getVenueName, query.getVenueName())
                .like(StrUtil.isNotEmpty(query.getVenueAddress()), StudyRoomVenueCatalogDO::getVenueAddress, query.getVenueAddress())
                .orderByDesc(StudyRoomVenueCatalogDO::getVenueId)
                .page(page.getPageSize(), (page.getPageIndex() - 1) * page.getPageSize());
        List<StudyRoomVenueCatalogInfoDTO> rows = venueCatalogPage.getList().stream()
                .map(venueCatalogDO -> MapstructUtils.convert(venueCatalogDO, StudyRoomVenueCatalogInfoDTO.class))
                .toList();
        return PageResultDTO.build(venueCatalogPage.getTotal(), rows);
    }

    @Override
    public List<StudyRoomVenueCatalogMapDTO> listAll() {
        List<StudyRoomVenueCatalogDO> venueCatalogDOList = venueCatalogRepository.findAll();
        return venueCatalogDOList.stream()
                .map(venueCatalogDO -> MapstructUtils.convert(venueCatalogDO, StudyRoomVenueCatalogMapDTO.class))
                .toList();
    }

    @Override
    public void batch(Long userId, StudyRoomVenueCatalogBatchReqDTO req) {
        taskExecutor.execute(() -> {
            String lockKey = StudyRoomCacheConstants.Lock.VENUE_CATALOG_BATCH_GENERATE;
            if (!RedisLockUtils.Locks.tryLockWithWatchdog(lockKey)) {
                log.error("门店批量生成任务正在执行中，本次触发已忽略，userId={}，req={}", userId, GsonUtils.toJson(req));
                return;
            }
            try {
                for (long venueId = req.getStartVenueId(); venueId <= req.getEndVenueId(); venueId++) {
                    this.doExecute(userId, venueId);
                }
            } catch (Exception e) {
                log.error("门店批量生成任务执行失败，userId={}，req={}", userId, GsonUtils.toJson(req), e);
            } finally {
                RedisLockUtils.Locks.unlock(lockKey);
            }
        });
    }

    @Override
    public void sync(Long userId) {
        taskExecutor.execute(() -> {
            String lockKey = StudyRoomCacheConstants.Lock.VENUE_CATALOG_BATCH_GENERATE;
            if (!RedisLockUtils.Locks.tryLockWithWatchdog(lockKey)) {
                log.error("门店每日同步任务正在执行中，本次触发已忽略，userId={}", userId);
                return;
            }
            try {
                Long maxVenueId = Convert.toLong(eruptDao.lambdaQuery(StudyRoomVenueCatalogDO.class).max(StudyRoomVenueCatalogDO::getVenueId));
                long currentVenueId = Objects.isNull(maxVenueId) ? 1L : maxVenueId + 1;
                while (true) {
                    this.doExecute(userId, currentVenueId);
                    StudyRoomVenueCatalogDO existVenueCatalogDO = venueCatalogRepository.findByVenueId(currentVenueId);
                    if (Objects.isNull(existVenueCatalogDO)) {
                        break;
                    }
                    currentVenueId++;
                }
            } catch (Exception e) {
                log.error("门店每日同步任务执行失败，userId={}", userId, e);
            } finally {
                RedisLockUtils.Locks.unlock(lockKey);
            }
        });
    }

    private void doExecute(Long userId, Long venueId) {
        try {
            StudyRoomVenueClientRespDTO venueDTO = venueV2ClientService.reserveVenueDetail(userId, venueId);
            StudyRoomVenueCatalogDO existVenueCatalogDO = venueCatalogRepository.findByVenueId(venueId);

            StudyRoomVenueCatalogDO venueCatalogDO = Objects.nonNull(existVenueCatalogDO) ? existVenueCatalogDO : new StudyRoomVenueCatalogDO();
            venueCatalogDO.setVenueId(venueId);
            venueCatalogDO.setVenueName(venueDTO.getVenueName());
            venueCatalogDO.setVenueAddress(venueDTO.getVenueAddress());
            venueCatalogDO.setVenueLat(venueDTO.getVenueLat());
            venueCatalogDO.setVenueLng(venueDTO.getVenueLng());
            venueCatalogRepository.save(venueCatalogDO);
            log.info("门店记录生成成功，userId={}，venueId={}", userId, venueId);
        } catch (Exception e) {
            log.error("门店记录生成失败，userId={}，venueId={}", userId, venueId, e);
        }
    }
}
