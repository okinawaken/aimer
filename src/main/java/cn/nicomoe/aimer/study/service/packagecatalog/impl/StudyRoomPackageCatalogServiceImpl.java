package cn.nicomoe.aimer.study.service.packagecatalog.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.convert.Convert;
import cn.hutool.core.util.StrUtil;
import cn.nicomoe.aimer.model.dto.PageResultDTO;
import cn.nicomoe.aimer.study.constant.StudyRoomCacheConstants;
import cn.nicomoe.aimer.study.enums.StudyRoomPackageShelfStatusEnum;
import cn.nicomoe.aimer.study.model.dto.StudyRoomBuyV2PackageConfirmClientReqDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomBuyV2PackageDetailClientRespDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomBuyV2PackageOptClientRespDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomPackageCatalogBatchReqDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomPackageCatalogInfoDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomPackageCatalogStatsDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomPackageCatalogTypeCountDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomPackageVenueDTO;
import cn.nicomoe.aimer.study.model.entity.StudyRoomPackageCatalogDO;
import cn.nicomoe.aimer.study.model.entity.StudyRoomPackageVenueDO;
import cn.nicomoe.aimer.study.model.query.StudyRoomPackageCatalogQuery;
import cn.nicomoe.aimer.study.repository.StudyRoomPackageCatalogRepository;
import cn.nicomoe.aimer.study.repository.StudyRoomPackageVenueRepository;
import cn.nicomoe.aimer.study.service.client.StudyRoomPackageService;
import cn.nicomoe.aimer.study.service.packagecatalog.StudyRoomPackageCatalogService;
import cn.nicomoe.aimer.util.CheckUtils;
import cn.nicomoe.aimer.util.GsonUtils;
import cn.nicomoe.aimer.util.MapstructUtils;
import cn.nicomoe.aimer.util.RedisLockUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.task.TaskExecutor;
import org.springframework.stereotype.Service;
import xyz.erupt.annotation.query.Direction;
import xyz.erupt.annotation.query.Sort;
import xyz.erupt.core.view.Page;
import xyz.erupt.core.view.SimplePage;
import xyz.erupt.jpa.dao.EruptDao;
import xyz.erupt.jpa.dao.EruptLambdaQuery;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;
import java.util.stream.LongStream;

@Slf4j
@Service
@RequiredArgsConstructor
public class StudyRoomPackageCatalogServiceImpl implements StudyRoomPackageCatalogService {

    private final EruptDao eruptDao;
    private final StudyRoomPackageCatalogRepository catalogRepository;
    private final StudyRoomPackageVenueRepository packageVenueRepository;
    private final StudyRoomPackageService packageService;
    private final TaskExecutor taskExecutor;

    @Override
    public PageResultDTO<StudyRoomPackageCatalogInfoDTO> page(Page page, StudyRoomPackageCatalogQuery query) {
        EruptLambdaQuery<StudyRoomPackageCatalogDO> lambdaQuery = eruptDao.lambdaQuery(StudyRoomPackageCatalogDO.class)
                .eq(Objects.nonNull(query.getPackageId()), StudyRoomPackageCatalogDO::getPackageId, query.getPackageId())
                .in(CollUtil.isNotEmpty(query.getPackageType()), StudyRoomPackageCatalogDO::getPackageType, query.getPackageType())
                .like(StrUtil.isNotEmpty(query.getPackageName()), StudyRoomPackageCatalogDO::getPackageName, query.getPackageName())
                .eq(Objects.nonNull(query.getShelfStatus()), StudyRoomPackageCatalogDO::getShelfStatus, query.getShelfStatus());
        if (Objects.nonNull(query.getVenueId())) {
            List<Long> venuePackageIdList = packageVenueRepository.findPackageIdsByVenueId(query.getVenueId());
            if (CollUtil.isEmpty(venuePackageIdList)) {
                return PageResultDTO.build();
            }
            lambdaQuery.in(StudyRoomPackageCatalogDO::getPackageId, venuePackageIdList);
        }
        Sort sort = CollUtil.getFirst(page.getSort());
        if (Objects.nonNull(sort)) {
            if (Objects.equals(Direction.DESC, sort.getDirection())) {
                lambdaQuery.orderByDesc(StudyRoomPackageCatalogDO::getPrice).orderByAsc(StudyRoomPackageCatalogDO::getPackageId);
            } else {
                lambdaQuery.orderByAsc(StudyRoomPackageCatalogDO::getPrice).orderByAsc(StudyRoomPackageCatalogDO::getPackageId);
            }
        }
        SimplePage<StudyRoomPackageCatalogDO> catalogPage = lambdaQuery.page(page.getPageSize(), (page.getPageIndex() - 1) * page.getPageSize());

        List<Long> packageIdList = catalogPage.getList().stream()
                .map(StudyRoomPackageCatalogDO::getPackageId)
                .toList();
        List<StudyRoomPackageVenueDO> roomPackageVenueDOList = packageVenueRepository.findAllByPackageIdIn(packageIdList);
        Map<Long, List<StudyRoomPackageVenueDO>> roomPackageVenueDOMap = roomPackageVenueDOList.stream()
                .collect(Collectors.groupingBy(StudyRoomPackageVenueDO::getPackageId));
        List<StudyRoomPackageCatalogInfoDTO> rows = catalogPage.getList().stream()
                .map(catalogDO -> this.toInfoDTO(catalogDO, roomPackageVenueDOMap.getOrDefault(catalogDO.getPackageId(), new ArrayList<>())))
                .toList();
        return PageResultDTO.build(catalogPage.getTotal(), rows);
    }

    @Override
    public StudyRoomPackageCatalogInfoDTO get(Long packageId) {
        StudyRoomPackageCatalogDO catalogDO = catalogRepository.findByPackageId(packageId);
        CheckUtils.throwIfNull(catalogDO, "套餐记录不存在");
        List<StudyRoomPackageVenueDO> venueRelationList = packageVenueRepository.findAllByPackageId(packageId);
        return this.toInfoDTO(catalogDO, venueRelationList);
    }

    @Override
    public List<StudyRoomPackageVenueDTO> listVenues() {
        StudyRoomBuyV2PackageOptClientRespDTO buyV2PackageOptClientRespDTO = packageService.buyV2PackageOptList(null, null);
        return buyV2PackageOptClientRespDTO.getVenueList().stream()
                .map(venue -> {
                    StudyRoomPackageVenueDTO venueDTO = new StudyRoomPackageVenueDTO();
                    venueDTO.setVenueId(venue.getId());
                    venueDTO.setVenueName(venue.getName());
                    return venueDTO;
                })
                .toList();
    }

    @Override
    public StudyRoomPackageCatalogStatsDTO stats(Integer shelfStatus) {
        Long total = catalogRepository.count();
        Map<Integer, String> storedTypeStrMap = catalogRepository.listDistinctPackageTypeStr().stream()
                .collect(Collectors.toMap(row -> Convert.toInt(row[0]), row -> Convert.toStr(row[1]), (first, second) -> first));
        List<Object[]> typeCountRows = catalogRepository.countGroupByPackageType(shelfStatus);
        List<StudyRoomPackageCatalogTypeCountDTO> typeCounts = typeCountRows.stream()
                .map(row -> {
                    StudyRoomPackageCatalogTypeCountDTO typeCountDTO = new StudyRoomPackageCatalogTypeCountDTO();
                    typeCountDTO.setPackageType(Convert.toInt(row[0]));
                    typeCountDTO.setPackageTypeStr(storedTypeStrMap.get(typeCountDTO.getPackageType()));
                    typeCountDTO.setCount(Convert.toLong(row[1], 0L));
                    return typeCountDTO;
                })
                .toList();

        StudyRoomPackageCatalogStatsDTO statsDTO = new StudyRoomPackageCatalogStatsDTO();
        statsDTO.setTotal(total);
        statsDTO.setTypeCounts(typeCounts);
        return statsDTO;
    }

    @Override
    public void batchGenerate(StudyRoomPackageCatalogBatchReqDTO req) {
        taskExecutor.execute(() -> {
            String lockKey = StudyRoomCacheConstants.Lock.PACKAGE_CATALOG_BATCH_GENERATE;
            if (!RedisLockUtils.Locks.tryLockWithWatchdog(lockKey)) {
                log.warn("套餐批量生成任务正在执行中，本次触发已忽略，req={}", GsonUtils.toJson(req));
                return;
            }
            try {
                this.doExecute(req);
            } catch (Exception e) {
                log.error("套餐批量生成任务执行失败，req={}", GsonUtils.toJson(req), e);
            } finally {
                RedisLockUtils.Locks.unlock(lockKey);
            }
        });
    }

    private void doExecute(StudyRoomPackageCatalogBatchReqDTO req) {
        List<CompletableFuture<Void>> futureList = LongStream.rangeClosed(req.getStartPackageId(), req.getEndPackageId())
                .mapToObj(packageId -> CompletableFuture.runAsync(() -> this.generatePackageCatalog(packageId), taskExecutor))
                .toList();
        CompletableFuture.allOf(futureList.toArray(CompletableFuture[]::new)).join();
    }

    private void generatePackageCatalog(Long packageId) {
        try {
            StudyRoomBuyV2PackageDetailClientRespDTO detailDTO = packageService.buyV2PackageDetail(packageId);
            if (Objects.isNull(detailDTO)) {
                return;
            }
            Integer shelfStatus = this.detectShelfStatus(packageId, detailDTO.getPackageType());

            StudyRoomPackageCatalogDO existCatalogDO = catalogRepository.findByPackageId(packageId);
            StudyRoomPackageCatalogDO catalogDO = Objects.nonNull(existCatalogDO) ? existCatalogDO : new StudyRoomPackageCatalogDO();
            catalogDO.setPackageId(packageId);
            catalogDO.setPackageName(detailDTO.getPackageName());
            catalogDO.setPackageType(detailDTO.getPackageType());
            catalogDO.setPackageTypeStr(detailDTO.getPackageTypeStr());
            catalogDO.setShelfStatus(shelfStatus);
            catalogDO.setPrice(detailDTO.getPackageAccountPriceYuan());
            catalogDO.setOriginalPrice(detailDTO.getOriginalPriceYuan());
            catalogRepository.save(catalogDO);

            this.syncPackageVenues(packageId);
            log.info("套餐记录生成成功，packageId={}，shelfStatus={}", packageId, catalogDO.getShelfStatus());
        } catch (Exception e) {
            log.debug("套餐记录生成失败，packageId={}，原因={}", packageId, e.getMessage());
        }
    }

    private Integer detectShelfStatus(Long packageId, Integer packageType) {
        StudyRoomBuyV2PackageConfirmClientReqDTO confirmReqDTO = new StudyRoomBuyV2PackageConfirmClientReqDTO();
        confirmReqDTO.setPackageId(packageId);
        confirmReqDTO.setVenueId(-1);
        confirmReqDTO.setPurchaseNum(1);
        confirmReqDTO.setPackageType(packageType);

        try {
            packageService.buyV2PackageConfirm(confirmReqDTO);
            return StudyRoomPackageShelfStatusEnum.ON_SHELF.getValue();
        } catch (Exception e) {
            if (StrUtil.contains(e.getMessage(), "请选可打卡门店")) {
                return StudyRoomPackageShelfStatusEnum.ON_SHELF.getValue();
            }
            return StudyRoomPackageShelfStatusEnum.OFF_SHELF.getValue();
        }
    }

    private void syncPackageVenues(Long packageId) {
        StudyRoomBuyV2PackageDetailClientRespDTO detailDTO = packageService.buyV2PackageDetail(packageId);
        if (Objects.isNull(detailDTO)) {
            return;
        }

        List<StudyRoomPackageVenueDO> relationList = detailDTO.getVenueList().stream()
                .map(venue -> {
                    StudyRoomPackageVenueDO relationDO = new StudyRoomPackageVenueDO();
                    relationDO.setPackageId(packageId);
                    relationDO.setVenueId(venue.getId());
                    relationDO.setVenueName(StrUtil.nullToEmpty(venue.getVenueName()));
                    return relationDO;
                })
                .toList();
        packageVenueRepository.deleteAllByPackageId(packageId);
        packageVenueRepository.saveAll(relationList);
    }

    private StudyRoomPackageCatalogInfoDTO toInfoDTO(StudyRoomPackageCatalogDO catalogDO, List<StudyRoomPackageVenueDO> venueRelationList) {
        StudyRoomPackageCatalogInfoDTO catalogInfoDTO = MapstructUtils.convert(catalogDO, StudyRoomPackageCatalogInfoDTO.class);

        List<StudyRoomPackageVenueDTO> venueDTOList = venueRelationList.stream()
                .map(relationDO -> {
                    StudyRoomPackageVenueDTO venueDTO = new StudyRoomPackageVenueDTO();
                    venueDTO.setVenueId(relationDO.getVenueId());
                    venueDTO.setVenueName(StrUtil.isNotBlank(relationDO.getVenueName()) ? relationDO.getVenueName() : "门店 #" + relationDO.getVenueId());
                    return venueDTO;
                })
                .toList();
        catalogInfoDTO.setVenueCount(CollUtil.size(venueDTOList));
        catalogInfoDTO.setVenueList(venueDTOList);
        return catalogInfoDTO;
    }
}
