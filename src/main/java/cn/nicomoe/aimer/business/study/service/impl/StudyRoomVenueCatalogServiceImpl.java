package cn.nicomoe.aimer.business.study.service.impl;

import cn.hutool.core.convert.Convert;
import cn.hutool.core.util.StrUtil;
import cn.nicomoe.aimer.business.study.constant.StudyRoomCacheConstants;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomVenueBatchReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomVenueClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomVenueInfoDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomVenueMapDTO;
import cn.nicomoe.aimer.business.study.model.entity.StudyRoomVenueDO;
import cn.nicomoe.aimer.business.study.model.query.StudyRoomVenueQuery;
import cn.nicomoe.aimer.business.study.repository.StudyRoomVenueRepository;
import cn.nicomoe.aimer.business.study.service.StudyRoomVenueCatalogService;
import cn.nicomoe.aimer.business.study.service.StudyRoomVenueV2Service;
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
    private final StudyRoomVenueRepository venueRepository;
    private final StudyRoomVenueV2Service venueV2Service;

    @Override
    public PageResultDTO<StudyRoomVenueInfoDTO> page(Page page, StudyRoomVenueQuery query) {
        SimplePage<StudyRoomVenueDO> venuePage = eruptDao.lambdaQuery(StudyRoomVenueDO.class)
                .eq(Objects.nonNull(query.getVenueId()), StudyRoomVenueDO::getVenueId, query.getVenueId())
                .like(StrUtil.isNotEmpty(query.getVenueName()), StudyRoomVenueDO::getVenueName, query.getVenueName())
                .like(StrUtil.isNotEmpty(query.getVenueAddress()), StudyRoomVenueDO::getVenueAddress, query.getVenueAddress())
                .orderByDesc(StudyRoomVenueDO::getVenueId)
                .page(page.getPageSize(), (page.getPageIndex() - 1) * page.getPageSize());
        List<StudyRoomVenueInfoDTO> rows = venuePage.getList().stream()
                .map(venueDO -> MapstructUtils.convert(venueDO, StudyRoomVenueInfoDTO.class))
                .toList();
        return PageResultDTO.build(venuePage.getTotal(), rows);
    }

    @Override
    public List<StudyRoomVenueMapDTO> listAll() {
        List<StudyRoomVenueDO> venueDOList = venueRepository.findAll();
        return venueDOList.stream()
                .map(venueDO -> MapstructUtils.convert(venueDO, StudyRoomVenueMapDTO.class))
                .toList();
    }

    @Override
    public void batch(Long userId, StudyRoomVenueBatchReqDTO req) {
        taskExecutor.execute(() -> {
            String lockKey = StudyRoomCacheConstants.Lock.VENUE_CATALOG_BATCH_GENERATE;
            if (!RedisLockUtils.Locks.tryLockWithWatchdog(lockKey)) {
                log.warn("门店批量生成任务正在执行中，本次触发已忽略，req={}", GsonUtils.toJson(req));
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
                log.warn("门店每日同步任务正在执行中，本次触发已忽略");
                return;
            }
            try {
                Long maxVenueId = Convert.toLong(eruptDao.lambdaQuery(StudyRoomVenueDO.class).max(StudyRoomVenueDO::getVenueId));
                long currentVenueId = Objects.isNull(maxVenueId) ? 1L : maxVenueId + 1;
                while (true) {
                    this.doExecute(userId, currentVenueId);
                    StudyRoomVenueDO existVenueDO = venueRepository.findByVenueId(currentVenueId);
                    if (Objects.isNull(existVenueDO)) {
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
            StudyRoomVenueClientRespDTO venueDTO = venueV2Service.reserveVenueDetail(userId, venueId);
            StudyRoomVenueDO existVenueDO = venueRepository.findByVenueId(venueId);

            StudyRoomVenueDO venueDO = Objects.nonNull(existVenueDO) ? existVenueDO : new StudyRoomVenueDO();
            venueDO.setVenueId(venueId);
            venueDO.setVenueName(venueDTO.getVenueName());
            venueDO.setVenueAddress(venueDTO.getVenueAddress());
            venueDO.setVenueLat(venueDTO.getVenueLat());
            venueDO.setVenueLng(venueDTO.getVenueLng());
            venueRepository.save(venueDO);
            log.info("门店记录生成成功，venueId={}", venueId);
        } catch (Exception e) {
            log.error("门店记录生成失败，venueId={}", venueId, e);
        }
    }
}
