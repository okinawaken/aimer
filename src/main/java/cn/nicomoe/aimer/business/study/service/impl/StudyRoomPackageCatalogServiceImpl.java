package cn.nicomoe.aimer.business.study.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.collection.ListUtil;
import cn.hutool.core.convert.Convert;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.StrUtil;
import cn.nicomoe.aimer.business.study.constant.StudyRoomCacheConstants;
import cn.nicomoe.aimer.business.study.enums.StudyRoomPackageOnSaleStatusEnum;
import cn.nicomoe.aimer.business.study.enums.StudyRoomPackageShelfStatusEnum;
import cn.nicomoe.aimer.business.study.enums.StudyRoomPackageTypeEnum;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyV2PackageConfirmClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyV2PackageDetailClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyV2PackageListClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyV2PackageListClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyV2PackageOptClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomIdNameClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomPackageCatalogBatchReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomPackageCatalogDurationOptionDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomPackageCatalogFilterOptionsDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomPackageCatalogInfoDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomPackageCatalogPackageTypeOptionDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomPackageCatalogVenueAreaDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomPackageCatalogVenueAreaOptionDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomPackageCatalogVenueDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomPackageItemClientRespDTO;
import cn.nicomoe.aimer.business.study.model.entity.StudyRoomPackageCatalogDO;
import cn.nicomoe.aimer.business.study.model.entity.StudyRoomPackageCatalogVenueAreaDO;
import cn.nicomoe.aimer.business.study.model.query.StudyRoomPackageCatalogQuery;
import cn.nicomoe.aimer.business.study.repository.StudyRoomPackageCatalogRepository;
import cn.nicomoe.aimer.business.study.repository.StudyRoomPackageCatalogVenueAreaRepository;
import cn.nicomoe.aimer.business.study.service.StudyRoomPackageCatalogRecommendService;
import cn.nicomoe.aimer.business.study.service.StudyRoomPackageCatalogService;
import cn.nicomoe.aimer.business.study.service.client.StudyRoomPackageClientService;
import cn.nicomoe.aimer.business.study.service.client.StudyRoomPackageV2ClientService;
import cn.nicomoe.aimer.model.dto.PageResultDTO;
import cn.nicomoe.aimer.util.CheckUtils;
import cn.nicomoe.aimer.util.GsonUtils;
import cn.nicomoe.aimer.util.MapstructUtils;
import cn.nicomoe.aimer.util.RedisLockUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.task.TaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import xyz.erupt.core.view.Page;
import xyz.erupt.core.view.SimplePage;
import xyz.erupt.jpa.dao.EruptDao;
import xyz.erupt.jpa.dao.EruptLambdaQuery;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;
import java.util.stream.LongStream;

@Slf4j
@Service
@RequiredArgsConstructor
public class StudyRoomPackageCatalogServiceImpl implements StudyRoomPackageCatalogService {

    private final EruptDao eruptDao;
    private final TaskExecutor taskExecutor;
    private final StudyRoomPackageClientService packageClientService;
    private final TransactionTemplate transactionTemplate;
    private final StudyRoomPackageV2ClientService packageV2ClientService;
    private final StudyRoomPackageCatalogRepository catalogRepository;
    private final StudyRoomPackageCatalogRecommendService packageCatalogRecommendService;
    private final StudyRoomPackageCatalogVenueAreaRepository packageCatalogVenueAreaRepository;

    @Override
    public PageResultDTO<StudyRoomPackageCatalogInfoDTO> page(Page page, StudyRoomPackageCatalogQuery query) {
        EruptLambdaQuery<StudyRoomPackageCatalogDO> lambdaQuery = eruptDao.lambdaQuery(StudyRoomPackageCatalogDO.class)
                .like(StrUtil.isNotEmpty(query.getPackageName()), StudyRoomPackageCatalogDO::getPackageName, query.getPackageName())
                .in(CollUtil.isNotEmpty(query.getPackageType()), StudyRoomPackageCatalogDO::getPackageType, query.getPackageType())
                .eq(Objects.nonNull(query.getOnSale()), StudyRoomPackageCatalogDO::getOnSale, query.getOnSale())
                .le(Objects.nonNull(query.getMaxTotalHours()), StudyRoomPackageCatalogDO::getTotalHours, query.getMaxTotalHours())
                .le(Objects.nonNull(query.getMaxPrice()), StudyRoomPackageCatalogDO::getPrice, query.getMaxPrice())
                .eq(StudyRoomPackageCatalogDO::getShelfStatus, StudyRoomPackageShelfStatusEnum.ON_SHELF.getValue())
                .orderByAsc(StudyRoomPackageCatalogDO::getPrice)
                .orderByDesc(StudyRoomPackageCatalogDO::getPackageId);
        if (Objects.nonNull(query.getVenueId()) || CollUtil.isNotEmpty(query.getVenueAreaId())) {
            List<Long> venueAreaPackageIdList = eruptDao.lambdaQuery(StudyRoomPackageCatalogVenueAreaDO.class)
                    .eq(Objects.nonNull(query.getVenueId()), StudyRoomPackageCatalogVenueAreaDO::getVenueId, query.getVenueId())
                    .in(CollUtil.isNotEmpty(query.getVenueAreaId()), StudyRoomPackageCatalogVenueAreaDO::getAreaId, query.getVenueAreaId())
                    .distinct()
                    .listSelect(StudyRoomPackageCatalogVenueAreaDO::getPackageId);
            if (CollUtil.isEmpty(venueAreaPackageIdList)) {
                return PageResultDTO.build();
            }
            lambdaQuery.in(StudyRoomPackageCatalogDO::getPackageId, venueAreaPackageIdList);
        }
        SimplePage<StudyRoomPackageCatalogDO> resultPage = lambdaQuery.page(page.getPageSize(), (page.getPageIndex() - 1) * page.getPageSize());

        List<Long> packageIdList = resultPage.getList().stream()
                .map(StudyRoomPackageCatalogDO::getPackageId)
                .toList();
        List<StudyRoomPackageCatalogVenueAreaDO> venueAreaRelationList = packageCatalogVenueAreaRepository.findAllByPackageIdIn(packageIdList);
        Map<Long, Map<Long, List<StudyRoomPackageCatalogVenueAreaDO>>> venueAreaRelationMap = venueAreaRelationList.stream()
                .collect(Collectors.groupingBy(StudyRoomPackageCatalogVenueAreaDO::getPackageId, LinkedHashMap::new,
                        Collectors.groupingBy(StudyRoomPackageCatalogVenueAreaDO::getVenueId, LinkedHashMap::new, Collectors.toList())));
        List<StudyRoomPackageCatalogInfoDTO> rows = resultPage.getList().stream()
                .map(catalogDO -> {
                    Map<Long, List<StudyRoomPackageCatalogVenueAreaDO>> venueAreaMap = venueAreaRelationMap.getOrDefault(catalogDO.getPackageId(), new LinkedHashMap<>());
                    return this.toInfoDTO(catalogDO, venueAreaMap);
                })
                .toList();
        return PageResultDTO.build(resultPage.getTotal(), rows);
    }

    @Override
    public StudyRoomPackageCatalogInfoDTO get(Long packageId) {
        StudyRoomPackageCatalogDO catalogDO = catalogRepository.findByPackageId(packageId);
        CheckUtils.throwIfNull(catalogDO, "套餐记录不存在");
        List<StudyRoomPackageCatalogVenueAreaDO> venueAreaRelationList = packageCatalogVenueAreaRepository.findAllByPackageId(packageId);
        Map<Long, List<StudyRoomPackageCatalogVenueAreaDO>> venueAreaaRelationMap = venueAreaRelationList.stream()
                .collect(Collectors.groupingBy(StudyRoomPackageCatalogVenueAreaDO::getVenueId, LinkedHashMap::new, Collectors.toList()));
        return this.toInfoDTO(catalogDO, venueAreaaRelationMap);
    }

    @Override
    public StudyRoomPackageCatalogFilterOptionsDTO getFilterOptions(StudyRoomPackageCatalogQuery query) {
        StudyRoomPackageCatalogFilterOptionsDTO optionsDTO = new StudyRoomPackageCatalogFilterOptionsDTO();
        optionsDTO.setPackageTypes(this.buildPackageTypeOptions());
        optionsDTO.setVenues(this.buildVenueOptions());
        optionsDTO.setDurations(this.buildDurationOptions(query));
        return optionsDTO;
    }

    @Override
    public void batchGenerate(Long userId, StudyRoomPackageCatalogBatchReqDTO req) {
        taskExecutor.execute(() -> {
            String lockKey = StudyRoomCacheConstants.Lock.PACKAGE_CATALOG_BATCH_GENERATE;
            if (!RedisLockUtils.Locks.tryLockWithWatchdog(lockKey)) {
                log.error("套餐批量生成任务正在执行中，本次触发已忽略，userId={}，req={}", userId, GsonUtils.toJson(req));
                return;
            }
            try {
                StudyRoomBuyV2PackageListClientRespDTO packageListRespDTO = packageV2ClientService.buyV2PackageList(userId, new StudyRoomBuyV2PackageListClientReqDTO());
                Set<Long> onSalePackageIdSet = CollUtil.emptyIfNull(packageListRespDTO.getPackageList()).stream().map(StudyRoomPackageItemClientRespDTO::getId).collect(Collectors.toSet());
                List<Long> packageIdList = LongStream.rangeClosed(req.getStartPackageId(), req.getEndPackageId())
                        .boxed()
                        .toList();
                CompletableFuture<?>[] futureList = ListUtil.split(packageIdList, 1000).stream()
                        .map(subPackageIdList -> CompletableFuture.runAsync(() -> subPackageIdList.forEach(packageId -> this.doExecute(userId, packageId, onSalePackageIdSet)), taskExecutor))
                        .toArray(CompletableFuture[]::new);
                CompletableFuture.allOf(futureList).join();
            } catch (Exception e) {
                log.error("套餐批量生成任务执行失败，userId={}，req={}", userId, GsonUtils.toJson(req), e);
            } finally {
                RedisLockUtils.Locks.unlock(lockKey);
            }
        });
    }

    @Override
    public void syncNewPackages(Long userId) {
        taskExecutor.execute(() -> {
            String lockKey = StudyRoomCacheConstants.Lock.PACKAGE_CATALOG_BATCH_GENERATE;
            if (!RedisLockUtils.Locks.tryLockWithWatchdog(lockKey)) {
                log.error("套餐每日同步任务正在执行中，本次触发已忽略，userId={}", userId);
                return;
            }
            try {
                StudyRoomBuyV2PackageListClientRespDTO packageListRespDTO = packageV2ClientService.buyV2PackageList(userId, new StudyRoomBuyV2PackageListClientReqDTO());
                Set<Long> onSalePackageIdSet = CollUtil.emptyIfNull(packageListRespDTO.getPackageList()).stream().map(StudyRoomPackageItemClientRespDTO::getId).collect(Collectors.toSet());
                Long maxPackageId = Convert.toLong(eruptDao.lambdaQuery(StudyRoomPackageCatalogDO.class).max(StudyRoomPackageCatalogDO::getPackageId));
                long currentPackageId = Objects.isNull(maxPackageId) ? 1L : maxPackageId + 1;
                while (true) {
                    this.doExecute(userId, currentPackageId, onSalePackageIdSet);
                    StudyRoomPackageCatalogDO existPackageCatalogDO = catalogRepository.findByPackageId(currentPackageId);
                    if (Objects.isNull(existPackageCatalogDO)) {
                        break;
                    }
                    currentPackageId++;
                }
            } catch (Exception e) {
                log.error("套餐每日同步任务执行失败，userId={}", userId, e);
            } finally {
                RedisLockUtils.Locks.unlock(lockKey);
            }
        });
    }

    private void doExecute(Long userId, Long packageId, Set<Long> onSalePackageIdSet) {
        try {
            StudyRoomBuyV2PackageDetailClientRespDTO detailDTO = packageV2ClientService.buyV2PackageDetail(userId, packageId);
            Integer shelfStatus = this.detectShelfStatus(userId, packageId, detailDTO.getPackageType());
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
            catalogDO.setConsumeUseNumDesc(detailDTO.getConsumeUseNumDesc());
            catalogDO.setTotalHours(packageCatalogRecommendService.calculateTotalHours(detailDTO.getConsumeUseNumDesc()));
            catalogDO.setMaxPerBuyNum(detailDTO.getMaxPerBuyNum());

            List<StudyRoomPackageCatalogVenueAreaDO> venueAreaRelationList = CollUtil.emptyIfNull(detailDTO.getVenueList()).stream()
                    .flatMap(venue -> CollUtil.emptyIfNull(venue.getVenueAreaList()).stream()
                            .map(area -> {
                                StudyRoomPackageCatalogVenueAreaDO relationDO = new StudyRoomPackageCatalogVenueAreaDO();
                                relationDO.setPackageId(packageId);
                                relationDO.setVenueId(venue.getId());
                                relationDO.setVenueName(venue.getVenueName());
                                relationDO.setAreaId(area.getId());
                                relationDO.setAreaName(area.getAreaName());
                                return relationDO;
                            }))
                    .toList();

            transactionTemplate.executeWithoutResult(status -> {
                catalogRepository.save(catalogDO);
                packageCatalogVenueAreaRepository.deleteByPackageId(packageId);
                packageCatalogVenueAreaRepository.flush();
                packageCatalogVenueAreaRepository.saveAll(venueAreaRelationList);
            });
            log.info("套餐记录生成成功，userId={}，packageId={}", userId, packageId);
        } catch (Exception e) {
            log.error("套餐记录生成失败，userId={}，packageId={}", userId, packageId, e);
        }
    }

    private Integer detectShelfStatus(Long userId, Long packageId, Integer packageType) {
        StudyRoomBuyV2PackageConfirmClientReqDTO confirmReqDTO = new StudyRoomBuyV2PackageConfirmClientReqDTO();
        confirmReqDTO.setPackageId(packageId);
        confirmReqDTO.setVenueId(-1L);
        confirmReqDTO.setPurchaseNum(1);
        confirmReqDTO.setPackageType(packageType);

        try {
            packageV2ClientService.buyV2PackageConfirm(userId, confirmReqDTO);
            return StudyRoomPackageShelfStatusEnum.ON_SHELF.getValue();
        } catch (Exception e) {
            if (StrUtil.containsAny(e.getMessage(), "请选可打卡门店", "您已超限购")) {
                return StudyRoomPackageShelfStatusEnum.ON_SHELF.getValue();
            }
            return StudyRoomPackageShelfStatusEnum.OFF_SHELF.getValue();
        }
    }

    private List<StudyRoomPackageCatalogPackageTypeOptionDTO> buildPackageTypeOptions() {
        Map<String, StudyRoomPackageCatalogPackageTypeOptionDTO> optionMap = new LinkedHashMap<>();
        for (StudyRoomPackageTypeEnum packageType : StudyRoomPackageTypeEnum.values()) {
            StudyRoomPackageCatalogPackageTypeOptionDTO optionDTO = optionMap.computeIfAbsent(packageType.getDescription(), packageTypeName -> {
                StudyRoomPackageCatalogPackageTypeOptionDTO newOptionDTO = new StudyRoomPackageCatalogPackageTypeOptionDTO();
                newOptionDTO.setPackageTypeName(packageTypeName);
                newOptionDTO.setPackageTypeValues(new ArrayList<>());
                return newOptionDTO;
            });
            optionDTO.getPackageTypeValues().add(packageType.getValue());
        }
        return new ArrayList<>(optionMap.values());
    }

    private List<StudyRoomPackageCatalogVenueDTO> buildVenueOptions() {
        StudyRoomBuyV2PackageOptClientRespDTO packageOptDTO = packageClientService.buyV2PackageOptList(null, null);
        Set<Long> venueIdSet = CollUtil.emptyIfNull(packageOptDTO.getVenueList()).stream()
                .map(StudyRoomIdNameClientRespDTO::getId)
                .collect(Collectors.toSet());
        if (CollUtil.isEmpty(venueIdSet)) {
            return new ArrayList<>();
        }
        List<StudyRoomPackageCatalogVenueAreaOptionDTO> venueAreaOptionList = eruptDao.lambdaQuery(StudyRoomPackageCatalogVenueAreaDO.class)
                .in(StudyRoomPackageCatalogVenueAreaDO::getVenueId, venueIdSet)
                .distinct()
                .listSelect(StudyRoomPackageCatalogVenueAreaOptionDTO.class,
                        StudyRoomPackageCatalogVenueAreaDO::getVenueId, StudyRoomPackageCatalogVenueAreaDO::getVenueName,
                        StudyRoomPackageCatalogVenueAreaDO::getAreaId, StudyRoomPackageCatalogVenueAreaDO::getAreaName);
        Map<Long, List<StudyRoomPackageCatalogVenueAreaOptionDTO>> venueAreaOptionMap = venueAreaOptionList.stream()
                .collect(Collectors.groupingBy(StudyRoomPackageCatalogVenueAreaOptionDTO::getVenueId, LinkedHashMap::new, Collectors.toList()));
        return venueAreaOptionMap.values().stream()
                .map(venueAreaOptions -> {
                    List<StudyRoomPackageCatalogVenueAreaDTO> venueAreaDTOList = venueAreaOptions.stream()
                            .map(venueAreaOption -> {
                                StudyRoomPackageCatalogVenueAreaDTO venueAreaDTO = new StudyRoomPackageCatalogVenueAreaDTO();
                                venueAreaDTO.setAreaId(venueAreaOption.getAreaId());
                                venueAreaDTO.setAreaName(venueAreaOption.getAreaName());
                                return venueAreaDTO;
                            })
                            .toList();

                    StudyRoomPackageCatalogVenueAreaOptionDTO firstOption = venueAreaOptions.get(0);
                    StudyRoomPackageCatalogVenueDTO venueDTO = new StudyRoomPackageCatalogVenueDTO();
                    venueDTO.setVenueId(firstOption.getVenueId());
                    venueDTO.setVenueName(firstOption.getVenueName());
                    venueDTO.setVenueAreaList(venueAreaDTOList);
                    return venueDTO;
                })
                .toList();
    }

    private List<StudyRoomPackageCatalogDurationOptionDTO> buildDurationOptions(StudyRoomPackageCatalogQuery query) {
        EruptLambdaQuery<StudyRoomPackageCatalogDO> lambdaQuery = eruptDao.lambdaQuery(StudyRoomPackageCatalogDO.class)
                .like(StrUtil.isNotEmpty(query.getPackageName()), StudyRoomPackageCatalogDO::getPackageName, query.getPackageName())
                .in(CollUtil.isNotEmpty(query.getPackageType()), StudyRoomPackageCatalogDO::getPackageType, query.getPackageType())
                .eq(Objects.nonNull(query.getOnSale()), StudyRoomPackageCatalogDO::getOnSale, query.getOnSale())
                .le(Objects.nonNull(query.getMaxTotalHours()), StudyRoomPackageCatalogDO::getTotalHours, query.getMaxTotalHours())
                .le(Objects.nonNull(query.getMaxPrice()), StudyRoomPackageCatalogDO::getPrice, query.getMaxPrice())
                .eq(StudyRoomPackageCatalogDO::getShelfStatus, StudyRoomPackageShelfStatusEnum.ON_SHELF.getValue())
                .distinct();
        if (Objects.nonNull(query.getVenueId()) || CollUtil.isNotEmpty(query.getVenueAreaId())) {
            List<Long> venueAreaPackageIdList = eruptDao.lambdaQuery(StudyRoomPackageCatalogVenueAreaDO.class)
                    .eq(Objects.nonNull(query.getVenueId()), StudyRoomPackageCatalogVenueAreaDO::getVenueId, query.getVenueId())
                    .in(CollUtil.isNotEmpty(query.getVenueAreaId()), StudyRoomPackageCatalogVenueAreaDO::getAreaId, query.getVenueAreaId())
                    .distinct()
                    .listSelect(StudyRoomPackageCatalogVenueAreaDO::getPackageId);
            if (CollUtil.isEmpty(venueAreaPackageIdList)) {
                return new ArrayList<>();
            }
            lambdaQuery.in(StudyRoomPackageCatalogDO::getPackageId, venueAreaPackageIdList);
        }
        return lambdaQuery.listSelect(StudyRoomPackageCatalogDO::getTotalHours).stream()
                .map(totalHours -> {
                    StudyRoomPackageCatalogDurationOptionDTO optionDTO = new StudyRoomPackageCatalogDurationOptionDTO();
                    optionDTO.setHours(totalHours);
                    if (totalHours < 24) {
                        optionDTO.setLabel(totalHours + " 小时以内");
                    } else if (totalHours <= 30 * 24) {
                        optionDTO.setLabel(NumberUtil.div((Number) totalHours, 24, 1).stripTrailingZeros().toPlainString() + " 天以内");
                    } else {
                        optionDTO.setLabel(NumberUtil.div((Number) totalHours, 30 * 24, 1).stripTrailingZeros().toPlainString() + " 个月以内");
                    }
                    return optionDTO;
                })
                .toList();
    }

    private StudyRoomPackageCatalogInfoDTO toInfoDTO(StudyRoomPackageCatalogDO catalogDO,
                                                     Map<Long, List<StudyRoomPackageCatalogVenueAreaDO>> venueAreaRelationMap) {
        List<StudyRoomPackageCatalogVenueDTO> venueDTOList = venueAreaRelationMap.values().stream()
                .map(venueAreaRelations -> {
                    List<StudyRoomPackageCatalogVenueAreaDTO> venueAreaDTOList = venueAreaRelations.stream()
                            .map(venueAreaRelationDO -> {
                                StudyRoomPackageCatalogVenueAreaDTO venueAreaDTO = new StudyRoomPackageCatalogVenueAreaDTO();
                                venueAreaDTO.setAreaId(venueAreaRelationDO.getAreaId());
                                venueAreaDTO.setAreaName(venueAreaRelationDO.getAreaName());
                                return venueAreaDTO;
                            })
                            .toList();

                    StudyRoomPackageCatalogVenueAreaDO firstRelation = venueAreaRelations.get(0);
                    StudyRoomPackageCatalogVenueDTO venueDTO = new StudyRoomPackageCatalogVenueDTO();
                    venueDTO.setVenueId(firstRelation.getVenueId());
                    venueDTO.setVenueName(firstRelation.getVenueName());
                    venueDTO.setVenueAreaList(venueAreaDTOList);
                    return venueDTO;
                })
                .toList();

        StudyRoomPackageCatalogInfoDTO catalogInfoDTO = MapstructUtils.convert(catalogDO, StudyRoomPackageCatalogInfoDTO.class);
        catalogInfoDTO.setVenueCount(CollUtil.size(venueDTOList));
        catalogInfoDTO.setVenueList(venueDTOList);
        return catalogInfoDTO;
    }
}
