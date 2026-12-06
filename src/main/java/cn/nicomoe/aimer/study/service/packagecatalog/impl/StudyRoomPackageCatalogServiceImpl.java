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
import cn.nicomoe.aimer.study.model.dto.StudyRoomIdNameClientRespDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomPackageCatalogBatchReqDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomPackageCatalogInfoDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomPackageCatalogStatsDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomPackageCatalogVenueAreaDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomPackageCatalogVenueAreaOptionDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomPackageCatalogVenueDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomPackageItemClientRespDTO;
import cn.nicomoe.aimer.study.model.entity.StudyRoomPackageCatalogDO;
import cn.nicomoe.aimer.study.model.entity.StudyRoomPackageCatalogVenueAreaDO;
import cn.nicomoe.aimer.study.model.query.StudyRoomPackageCatalogQuery;
import cn.nicomoe.aimer.study.repository.StudyRoomPackageCatalogRepository;
import cn.nicomoe.aimer.study.repository.StudyRoomPackageCatalogVenueAreaRepository;
import cn.nicomoe.aimer.study.service.client.StudyRoomPackageService;
import cn.nicomoe.aimer.study.service.packagecatalog.StudyRoomPackageCatalogRecommendService;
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
import xyz.erupt.upms.model.EruptUser;
import xyz.erupt.upms.service.EruptUserService;

import java.util.ArrayList;
import java.util.HashMap;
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
    private final TaskExecutor taskExecutor;
    private final EruptUserService eruptUserService;
    private final StudyRoomPackageCatalogRepository catalogRepository;
    private final StudyRoomPackageCatalogVenueAreaRepository packageCatalogVenueAreaRepository;
    private final StudyRoomPackageService packageService;
    private final StudyRoomPackageCatalogRecommendService packageCatalogRecommendService;

    @Override
    public PageResultDTO<StudyRoomPackageCatalogInfoDTO> page(Page page, StudyRoomPackageCatalogQuery query) {
        EruptLambdaQuery<StudyRoomPackageCatalogDO> lambdaQuery = eruptDao.lambdaQuery(StudyRoomPackageCatalogDO.class)
                .in(CollUtil.isNotEmpty(query.getPackageType()), StudyRoomPackageCatalogDO::getPackageType, query.getPackageType())
                .like(StrUtil.isNotEmpty(query.getPackageName()), StudyRoomPackageCatalogDO::getPackageName, query.getPackageName())
                .eq(StrUtil.isNotEmpty(query.getConsumeUseNumDesc()), StudyRoomPackageCatalogDO::getConsumeUseNumDesc, query.getConsumeUseNumDesc())
                .eq(Objects.nonNull(query.getOnSale()), StudyRoomPackageCatalogDO::getOnSale, query.getOnSale())
                .eq(StudyRoomPackageCatalogDO::getShelfStatus, StudyRoomPackageShelfStatusEnum.ON_SHELF.getValue())
                .orderByAsc(StudyRoomPackageCatalogDO::getPrice)
                .orderByDesc(StudyRoomPackageCatalogDO::getId);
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
        this.excludeNonAdminKeywords(lambdaQuery);
        SimplePage<StudyRoomPackageCatalogDO> resultPage = lambdaQuery.page(page.getPageSize(), (page.getPageIndex() - 1) * page.getPageSize());

        List<Long> packageIdList = resultPage.getList().stream()
                .map(StudyRoomPackageCatalogDO::getPackageId)
                .toList();
        List<StudyRoomPackageCatalogVenueAreaDO> venueAreaRelationList = packageCatalogVenueAreaRepository.findAllByPackageIdIn(packageIdList);
        Map<Long, Map<Long, List<StudyRoomPackageCatalogVenueAreaDO>>> venueAreaRelationMap = venueAreaRelationList.stream()
                .collect(Collectors.groupingBy(StudyRoomPackageCatalogVenueAreaDO::getPackageId, Collectors.groupingBy(StudyRoomPackageCatalogVenueAreaDO::getVenueId, Collectors.toList())));
        List<StudyRoomPackageCatalogInfoDTO> rows = resultPage.getList().stream()
                .map(catalogDO -> {
                    Map<Long, List<StudyRoomPackageCatalogVenueAreaDO>> venueAreaMap = venueAreaRelationMap.getOrDefault(catalogDO.getPackageId(), new HashMap<>());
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
                .collect(Collectors.groupingBy(StudyRoomPackageCatalogVenueAreaDO::getVenueId, Collectors.toList()));
        return this.toInfoDTO(catalogDO, venueAreaaRelationMap);
    }

    @Override
    public List<StudyRoomPackageCatalogVenueDTO> listVenueOptions() {
        StudyRoomBuyV2PackageOptClientRespDTO packageOptDTO = packageService.buyV2PackageOptList(null, null);
        Set<Long> venueIdSet = packageOptDTO.getVenueList().stream()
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
                .collect(Collectors.groupingBy(StudyRoomPackageCatalogVenueAreaOptionDTO::getVenueId, Collectors.toList()));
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

    @Override
    public List<String> listDurationOptions(StudyRoomPackageCatalogQuery query) {
        EruptLambdaQuery<StudyRoomPackageCatalogDO> lambdaQuery = eruptDao.lambdaQuery(StudyRoomPackageCatalogDO.class)
                .in(CollUtil.isNotEmpty(query.getPackageType()), StudyRoomPackageCatalogDO::getPackageType, query.getPackageType())
                .like(StrUtil.isNotEmpty(query.getPackageName()), StudyRoomPackageCatalogDO::getPackageName, query.getPackageName())
                .eq(StrUtil.isNotEmpty(query.getConsumeUseNumDesc()), StudyRoomPackageCatalogDO::getConsumeUseNumDesc, query.getConsumeUseNumDesc())
                .eq(Objects.nonNull(query.getOnSale()), StudyRoomPackageCatalogDO::getOnSale, query.getOnSale())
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
        return lambdaQuery.listSelect(StudyRoomPackageCatalogDO::getConsumeUseNumDesc);
    }

    @Override
    public StudyRoomPackageCatalogStatsDTO stats() {
        long count = catalogRepository.count();

        StudyRoomPackageCatalogStatsDTO statsDTO = new StudyRoomPackageCatalogStatsDTO();
        statsDTO.setTotal(count);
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
                Long maxPackageId = Convert.toLong(eruptDao.lambdaQuery(StudyRoomPackageCatalogDO.class).max(StudyRoomPackageCatalogDO::getPackageId));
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
            catalogDO.setConsumeUseNumDesc(detailDTO.getConsumeUseNumDesc());
            catalogRepository.save(catalogDO);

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
            packageCatalogVenueAreaRepository.deleteByPackageId(packageId);
            packageCatalogVenueAreaRepository.saveAll(venueAreaRelationList);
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
        catalogInfoDTO.setPriceHour(packageCatalogRecommendService.calculatePriceHour(catalogInfoDTO));
        return catalogInfoDTO;
    }

    private void excludeNonAdminKeywords(EruptLambdaQuery<StudyRoomPackageCatalogDO> lambdaQuery) {
        EruptUser eruptUser = eruptUserService.getCurrentEruptUser();
        if (!eruptUser.getIsAdmin()) {
            List<String> blackPackageNameList = List.of(
                    // 赠送/补时长/员工等内部或补偿类
                    "赠送", "员工", "补时长", "过期", "加赠", "学委", "管理员",
                    // 测试/占位/勿拍类
                    "测试", "test", "勿拍", "误拍", "占位", "演示", "作废", "停用", "请勿",
                    // 1 分钱测试类
                    "1分钱", "一分钱",
                    // 复制/副本类
                    "复制", "副本", "拷贝",
                    // 补差/补卡/押金类
                    "补差", "补卡", "押金", "定金",
                    // 内部/客服/值班类
                    "内部", "客服", "前台", "值班", "微信", "电话", "联系",
                    // 免费/福利类
                    "免费", "福利", "白嫖"
            );
            String packageNameField = StudyRoomPackageCatalogDO.class.getSimpleName() + ".packageName";
            for (int i = 0; i < blackPackageNameList.size(); i++) {
                String paramName = "excludePackageNameKeyword" + i;
                lambdaQuery.addCondition(packageNameField + " not like :" + paramName, Map.of(paramName, "%" + blackPackageNameList.get(i) + "%"));
            }
        }
    }
}
