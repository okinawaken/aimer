package cn.nicomoe.aimer.study.service.packagecatalog.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.convert.Convert;
import cn.hutool.core.util.StrUtil;
import cn.nicomoe.aimer.model.dto.PageResultDTO;
import cn.nicomoe.aimer.study.constant.StudyRoomCacheConstants;
import cn.nicomoe.aimer.study.enums.StudyRoomPackageOnSaleStatusEnum;
import cn.nicomoe.aimer.study.enums.StudyRoomPackageShelfStatusEnum;
import cn.nicomoe.aimer.study.model.dto.StudyRoomBuyV2PackageConfirmClientReqDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomBuyV2PackageDetailClientRespDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomBuyV2PackageListClientReqDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomBuyV2PackageListClientRespDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomBuyV2PackageOptClientRespDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomPackageCatalogBatchReqDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomPackageCatalogInfoDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomPackageCatalogStatsDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomPackageCatalogTypeCountDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomPackageItemClientRespDTO;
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
import xyz.erupt.core.view.Page;
import xyz.erupt.core.view.SimplePage;
import xyz.erupt.jpa.dao.EruptDao;
import xyz.erupt.jpa.dao.EruptLambdaQuery;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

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
                .eq(Objects.nonNull(query.getShelfStatus()), StudyRoomPackageCatalogDO::getShelfStatus, query.getShelfStatus())
                .eq(Objects.nonNull(query.getOnSale()), StudyRoomPackageCatalogDO::getOnSale, query.getOnSale())
                .orderByAsc(StudyRoomPackageCatalogDO::getPrice)
                .orderByDesc(StudyRoomPackageCatalogDO::getId);
        if (Objects.nonNull(query.getVenueId())) {
            List<Long> venuePackageIdList = packageVenueRepository.findPackageIdsByVenueId(query.getVenueId());
            if (CollUtil.isEmpty(venuePackageIdList)) {
                return PageResultDTO.build();
            }
            lambdaQuery.in(StudyRoomPackageCatalogDO::getPackageId, venuePackageIdList);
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
    public StudyRoomPackageCatalogStatsDTO stats(Integer shelfStatus, Integer onSale) {
        Long total = catalogRepository.count();
        Map<Integer, String> storedTypeStrMap = catalogRepository.listDistinctPackageTypeStr().stream()
                .collect(Collectors.toMap(row -> Convert.toInt(row[0]), row -> Convert.toStr(row[1]), (first, second) -> first));
        List<Object[]> typeCountRows = catalogRepository.countGroupByPackageType(shelfStatus, onSale);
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
                Set<Long> onSalePackageIdSet = this.listOnSalePackageIdSet();
                for (long packageId = req.getStartPackageId(); packageId <= req.getEndPackageId(); packageId++) {
                    this.doExecute(packageId, onSalePackageIdSet);
                }
            } catch (Exception e) {
                log.error("套餐批量生成任务执行失败，req={}", GsonUtils.toJson(req), e);
            } finally {
                RedisLockUtils.Locks.unlock(lockKey);
            }
        });
    }

    @Override
    public void syncNewPackages() {
        taskExecutor.execute(() -> {
            String lockKey = StudyRoomCacheConstants.Lock.PACKAGE_CATALOG_BATCH_GENERATE;
            if (!RedisLockUtils.Locks.tryLockWithWatchdog(lockKey)) {
                log.warn("套餐每日同步任务正在执行中，本次触发已忽略");
                return;
            }
            try {
                Set<Long> onSalePackageIdSet = this.listOnSalePackageIdSet();
                Long maxPackageId = catalogRepository.findMaxPackageId();
                long currentPackageId = Objects.isNull(maxPackageId) ? 1L : maxPackageId + 1;
                while (true) {
                    this.doExecute(currentPackageId, onSalePackageIdSet);
                    StudyRoomPackageCatalogDO existPackageCatalogDO = catalogRepository.findByPackageId(currentPackageId);
                    if (Objects.isNull(existPackageCatalogDO)) {
                        break;
                    }
                    currentPackageId++;
                }
            } catch (Exception e) {
                log.error("套餐每日同步任务执行失败", e);
            } finally {
                RedisLockUtils.Locks.unlock(lockKey);
            }
        });
    }

    private void doExecute(Long packageId, Set<Long> onSalePackageIdSet) {
        try {
            StudyRoomBuyV2PackageDetailClientRespDTO detailDTO = packageService.buyV2PackageDetail(packageId);
            Integer shelfStatus = this.detectShelfStatus(packageId, detailDTO.getPackageType());
            StudyRoomPackageCatalogDO existCatalogDO = catalogRepository.findByPackageId(packageId);

            StudyRoomPackageCatalogDO catalogDO = Objects.nonNull(existCatalogDO) ? existCatalogDO : new StudyRoomPackageCatalogDO();
            catalogDO.setPackageId(packageId);
            catalogDO.setPackageName(detailDTO.getPackageName());
            catalogDO.setPackageType(detailDTO.getPackageType());
            catalogDO.setPackageTypeStr(detailDTO.getPackageTypeStr());
            catalogDO.setShelfStatus(shelfStatus);
            catalogDO.setOnSale(onSalePackageIdSet.contains(packageId) ? StudyRoomPackageOnSaleStatusEnum.ON_SALE.getValue() : StudyRoomPackageOnSaleStatusEnum.NOT_ON_SALE.getValue());
            catalogDO.setPrice(detailDTO.getPackageAccountPriceYuan());
            catalogDO.setOriginalPrice(detailDTO.getOriginalPriceYuan());
            catalogRepository.save(catalogDO);

            List<StudyRoomPackageVenueDO> relationList = CollUtil.emptyIfNull(detailDTO.getVenueList()).stream()
                    .map(venue -> {
                        StudyRoomPackageVenueDO relationDO = new StudyRoomPackageVenueDO();
                        relationDO.setPackageId(packageId);
                        relationDO.setVenueId(venue.getId());
                        relationDO.setVenueName(venue.getVenueName());
                        return relationDO;
                    })
                    .toList();
            packageVenueRepository.deleteByPackageId(packageId);
            packageVenueRepository.saveAll(relationList);
            log.info("套餐记录生成成功，packageId={}", packageId);
        } catch (Exception e) {
            log.debug("套餐记录生成失败，packageId={}，原因={}", packageId, e.getMessage());
        }
    }

    private Set<Long> listOnSalePackageIdSet() {
        StudyRoomBuyV2PackageListClientRespDTO packageListRespDTO = packageService.buyV2PackageList(new StudyRoomBuyV2PackageListClientReqDTO());
        return CollUtil.emptyIfNull(packageListRespDTO.getPackageList()).stream()
                .map(StudyRoomPackageItemClientRespDTO::getId)
                .collect(Collectors.toSet());
    }

    private Integer detectShelfStatus(Long packageId, Integer packageType) {
        StudyRoomBuyV2PackageConfirmClientReqDTO confirmReqDTO = new StudyRoomBuyV2PackageConfirmClientReqDTO();
        confirmReqDTO.setPackageId(packageId);
        confirmReqDTO.setVenueId(-1L);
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

    private StudyRoomPackageCatalogInfoDTO toInfoDTO(StudyRoomPackageCatalogDO catalogDO, List<StudyRoomPackageVenueDO> venueRelationList) {
        List<StudyRoomPackageVenueDTO> venueDTOList = venueRelationList.stream()
                .map(relationDO -> {
                    StudyRoomPackageVenueDTO venueDTO = new StudyRoomPackageVenueDTO();
                    venueDTO.setVenueId(relationDO.getVenueId());
                    venueDTO.setVenueName(relationDO.getVenueName());
                    return venueDTO;
                })
                .toList();

        StudyRoomPackageCatalogInfoDTO catalogInfoDTO = MapstructUtils.convert(catalogDO, StudyRoomPackageCatalogInfoDTO.class);
        catalogInfoDTO.setVenueCount(CollUtil.size(venueDTOList));
        catalogInfoDTO.setVenueList(venueDTOList);
        return catalogInfoDTO;
    }
}
