package cn.nicomoe.aimer.business.study.config.tool;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.convert.Convert;
import cn.hutool.core.util.StrUtil;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAiAssistantCurrentIdentityDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAiAssistantErrorDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAiAssistantIdentityCandidateDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAiAssistantIdentityCandidateListDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAiAssistantOrderDraftReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAiAssistantOrderListDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAiAssistantOrderSummaryDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAiAssistantPackageDetailDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAiAssistantPackageItemDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAiAssistantPackageListDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAiAssistantUserPackageListDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAiAssistantUserPackageSummaryDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAiAssistantVenueDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAiAssistantVenueListDTO;
import cn.nicomoe.aimer.business.study.enums.StudyRoomAiAssistantCardTypeEnum;
import cn.nicomoe.aimer.business.study.service.StudyRoomAiAssistantDraftService;
import cn.nicomoe.aimer.business.study.service.StudyRoomAiAssistantService;
import cn.nicomoe.aimer.business.study.enums.StudyRoomPackageOnSaleStatusEnum;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyV2PackageDetailClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomPackageCatalogInfoDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomPackageCatalogVenueDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomPackageVenueClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserOrderClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserOrderListClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomTokenRecordInfoDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserConfigDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserDetailClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserPackageItemClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserPackageListClientRespDTO;
import cn.nicomoe.aimer.business.study.model.query.StudyRoomPackageCatalogQuery;
import cn.nicomoe.aimer.business.study.model.query.StudyRoomTokenRecordQuery;
import cn.nicomoe.aimer.business.study.service.StudyRoomPackageCatalogService;
import cn.nicomoe.aimer.business.study.service.StudyRoomPackageService;
import cn.nicomoe.aimer.business.study.service.StudyRoomTokenRecordService;
import cn.nicomoe.aimer.business.study.service.StudyRoomUserService;
import cn.nicomoe.aimer.business.study.service.StudyRoomUserSettingService;
import cn.nicomoe.aimer.model.dto.PageResultDTO;
import cn.nicomoe.aimer.util.CheckUtils;
import cn.nicomoe.aimer.util.GsonUtils;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import xyz.erupt.ai.constants.AiConst;
import xyz.erupt.annotation.ai.AiToolbox;
import xyz.erupt.core.context.MetaContext;
import xyz.erupt.core.view.Page;
import xyz.erupt.upms.service.EruptUserService;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * AI 套餐助手工具集：只读查询 + 无副作用的草稿/身份切换卡生成。
 * 工具结果统一返回 JSON 字符串；预期内的失败返回错误卡片（{@code cardType=0}），让模型向用户解释。
 */
@Slf4j
@AiToolbox
@Component
@RequiredArgsConstructor
public class StudyRoomAiAssistantTools {

    private final StudyRoomAiAssistantService aiService;
    private final StudyRoomAiAssistantDraftService draftService;
    private final StudyRoomPackageCatalogService catalogService;
    private final StudyRoomPackageService packageService;
    private final StudyRoomTokenRecordService tokenRecordService;
    private final StudyRoomUserSettingService settingService;
    private final StudyRoomUserService userService;
    private final EruptUserService eruptUserService;

    @Tool("搜索自习室套餐。返回本地套餐库的上架且在售套餐，可按名称、套餐类型、门店、座位区域、预算与排序方式筛选。每个套餐带有 consumeUseNumDesc 原始时长文案，需要判断时长时由你自行理解该文案；价格是本地快照，生成订单草稿时会再次实时核验。")
    public String studyRoomSearchPackages(
            @P("套餐名称关键词，模糊匹配，可为空") String keyword,
            @P("套餐类型编码，可为空；未知时不要传") Integer packageType,
            @P("门店 ID，可为空") Long venueId,
            @P("座位区域 ID，可为空") Long venueAreaId,
            @P("预算上限（元，按套餐总价），可为空") Double maxPrice,
            @P("排序方式：PRICE_HOUR 按每小时价格（默认），PRICE 按总价") String sortBy,
            @P("返回条数，默认 5，最大 10") Integer limit) {
        return this.safe("studyRoomSearchPackages", () -> {
            StudyRoomPackageCatalogQuery query = new StudyRoomPackageCatalogQuery();
            query.setPackageName(StrUtil.trimToNull(keyword));
            if (Objects.nonNull(packageType)) {
                query.setPackageType(List.of(packageType));
            }
            query.setVenueId(venueId);
            if (Objects.nonNull(venueAreaId)) {
                query.setVenueAreaId(List.of(venueAreaId));
            }
            query.setOnSale(StudyRoomPackageOnSaleStatusEnum.ON_SALE.getValue());
            PageResultDTO<StudyRoomPackageCatalogInfoDTO> pageResult = catalogService.page(
                    new Page(1, 200), query);

            List<StudyRoomAiAssistantPackageItemDTO> filteredItems = CollUtil.emptyIfNull(pageResult.getRows()).stream()
                    .map(this::toPackageItem)
                    .filter(item -> Objects.isNull(maxPrice)
                            || (Objects.nonNull(item.getPrice())
                            && item.getPrice().compareTo(BigDecimal.valueOf(maxPrice)) <= 0))
                    .sorted(this.packageComparator(sortBy))
                    .toList();
            int safeLimit = Objects.isNull(limit) || limit < 1
                    ? 5
                    : Math.min(limit, 10);

            StudyRoomAiAssistantPackageListDTO listDTO = new StudyRoomAiAssistantPackageListDTO();
            listDTO.setCardType(StudyRoomAiAssistantCardTypeEnum.PACKAGE_LIST.getValue());
            listDTO.setTotal(filteredItems.size());
            listDTO.setItems(filteredItems.stream().limit(safeLimit).toList());
            return GsonUtils.toJson(listDTO);
        });
    }

    @Tool("查看单个套餐的详情与实时价格。会调用上游实时详情接口；失败时退化为本地套餐库价格并给出 warning。")
    public String studyRoomPackageDetail(@P("套餐 ID") Long packageId) {
        return this.safe("studyRoomPackageDetail", () -> {
            CheckUtils.throwIfNull(packageId, "套餐 ID 不能为空");
            StudyRoomPackageCatalogInfoDTO catalogDTO = catalogService.get(packageId);
            StudyRoomAiAssistantPackageDetailDTO detailCardDTO = new StudyRoomAiAssistantPackageDetailDTO();
            detailCardDTO.setCardType(StudyRoomAiAssistantCardTypeEnum.PACKAGE_DETAIL.getValue());
            detailCardDTO.setPackageId(packageId);
            detailCardDTO.setPackageName(catalogDTO.getPackageName());
            detailCardDTO.setPackageType(catalogDTO.getPackageType());
            detailCardDTO.setPackageTypeStr(catalogDTO.getPackageTypeStr());
            detailCardDTO.setConsumeUseNumDesc(catalogDTO.getConsumeUseNumDesc());
            detailCardDTO.setPrice(catalogDTO.getPrice());
            detailCardDTO.setOriginalPrice(catalogDTO.getOriginalPrice());
            detailCardDTO.setMaxPerBuyNum(catalogDTO.getMaxPerBuyNum());
            detailCardDTO.setOnSale(catalogDTO.getOnSale());
            detailCardDTO.setShelfStatus(catalogDTO.getShelfStatus());
            detailCardDTO.setVenues(this.toVenueDTOs(catalogDTO.getVenueList()));
            detailCardDTO.setPriceSource("LOCAL");
            try {
                StudyRoomBuyV2PackageDetailClientRespDTO realtimeDTO = packageService.buyV2PackageDetail(packageId);
                if (Objects.nonNull(realtimeDTO)) {
                    detailCardDTO.setPackageName(StrUtil.blankToDefault(realtimeDTO.getPackageName(),
                            detailCardDTO.getPackageName()));
                    detailCardDTO.setPackageType(realtimeDTO.getPackageType());
                    detailCardDTO.setPackageTypeStr(realtimeDTO.getPackageTypeStr());
                    detailCardDTO.setConsumeUseNumDesc(realtimeDTO.getConsumeUseNumDesc());
                    detailCardDTO.setValidTimeDesc(realtimeDTO.getValidTimeDesc());
                    detailCardDTO.setSettleHourDesc(realtimeDTO.getSettleHourDesc());
                    detailCardDTO.setUseAreasDesc(realtimeDTO.getUseAreasDesc());
                    if (Objects.nonNull(realtimeDTO.getPackageAccountPriceYuan())) {
                        detailCardDTO.setPrice(realtimeDTO.getPackageAccountPriceYuan());
                    }
                    if (Objects.nonNull(realtimeDTO.getOriginalPriceYuan())) {
                        detailCardDTO.setOriginalPrice(realtimeDTO.getOriginalPriceYuan());
                    }
                    if (Objects.nonNull(realtimeDTO.getMaxPerBuyNum())) {
                        detailCardDTO.setMaxPerBuyNum(realtimeDTO.getMaxPerBuyNum());
                    }
                    if (CollUtil.isNotEmpty(realtimeDTO.getVenueList())) {
                        detailCardDTO.setVenues(this.toRealtimeVenueDTOs(realtimeDTO.getVenueList()));
                    }
                    detailCardDTO.setPriceSource("REALTIME");
                }
            } catch (Exception e) {
                log.warn("AI 套餐详情实时接口失败，packageId={}，message={}", packageId, e.getMessage());
                detailCardDTO.setWarning("实时详情暂时不可用，当前展示本地套餐库价格，下单前会再次核验");
            }
            return GsonUtils.toJson(detailCardDTO);
        });
    }

    @Tool("列出自习室门店，用于让用户选择下单门店。")
    public String studyRoomListVenues() {
        return this.safe("studyRoomListVenues", () -> {
            StudyRoomAiAssistantVenueListDTO listDTO = new StudyRoomAiAssistantVenueListDTO();
            listDTO.setCardType(StudyRoomAiAssistantCardTypeEnum.VENUE_LIST.getValue());
            listDTO.setItems(this.toVenueDTOs(catalogService.listVenueOptions()));
            return GsonUtils.toJson(listDTO);
        });
    }

    @Tool("按手机号搜索执行身份，最多返回 5 条。只用于查找，不会切换身份。")
    public String studyRoomSearchIdentities(@P("手机号，可为空") String mobile) {
        return this.safe("studyRoomSearchIdentities", () -> {
            StudyRoomTokenRecordQuery query = new StudyRoomTokenRecordQuery();
            query.setMobile(StrUtil.trimToNull(mobile));
            PageResultDTO<StudyRoomTokenRecordInfoDTO> pageResult = tokenRecordService.page(new Page(1, 5), query);
            StudyRoomAiAssistantIdentityCandidateListDTO listDTO = new StudyRoomAiAssistantIdentityCandidateListDTO();
            listDTO.setCardType(StudyRoomAiAssistantCardTypeEnum.IDENTITY_CANDIDATES.getValue());
            listDTO.setItems(CollUtil.emptyIfNull(pageResult.getRows()).stream()
                    .map(recordDTO -> {
                        StudyRoomAiAssistantIdentityCandidateDTO candidateDTO = new StudyRoomAiAssistantIdentityCandidateDTO();
                        candidateDTO.setTokenRecordId(recordDTO.getId());
                        candidateDTO.setUserName(recordDTO.getUserName());
                        candidateDTO.setNickname(recordDTO.getNickname());
                        candidateDTO.setMobile(recordDTO.getMobile());
                        return candidateDTO;
                    })
                    .toList());
            return GsonUtils.toJson(listDTO);
        });
    }

    @Tool("查看当前账号绑定的小程序执行身份。")
    public String studyRoomCurrentIdentity() {
        return this.safe("studyRoomCurrentIdentity", () -> {
            Long userId = this.currentUid();
            StudyRoomUserConfigDTO config = settingService.get(userId);
            StudyRoomAiAssistantCurrentIdentityDTO identityDTO = new StudyRoomAiAssistantCurrentIdentityDTO();
            identityDTO.setToken(config.getToken());
            identityDTO.setAppid(config.getAppid());
            if (StrUtil.isNotBlank(config.getToken())) {
                StudyRoomUserDetailClientRespDTO userDetail = userService.userDetail();
                identityDTO.setUserName(userDetail.getUserName());
                identityDTO.setNickname(userDetail.getNickName());
                identityDTO.setMobile(userDetail.getMobile());
            }
            return GsonUtils.toJson(identityDTO);
        });
    }

    @Tool("生成切换执行身份的确认卡。不会真正切换；必须等用户在页面上点击确认，切换会持久影响该后台账号的所有页面与自动任务。")
    public String studyRoomPrepareIdentitySwitch(@P("凭证记录 ID，来自身份搜索结果") Long tokenRecordId) {
        return this.safe("studyRoomPrepareIdentitySwitch", () -> {
            CheckUtils.throwIfNull(tokenRecordId, "凭证记录 ID 不能为空");
            return GsonUtils.toJson(aiService.prepareIdentitySwitch(this.currentUid(), tokenRecordId));
        });
    }

    @Tool("查询当前执行身份的订单，最多返回 5 条。")
    public String studyRoomListOrders() {
        return this.safe("studyRoomListOrders", () -> {
            StudyRoomUserOrderListClientRespDTO orderListDTO = packageService.userOrderList();
            CheckUtils.throwIfNull(orderListDTO, "未获取到订单数据");
            StudyRoomAiAssistantOrderListDTO listDTO = new StudyRoomAiAssistantOrderListDTO();
            listDTO.setCardType(StudyRoomAiAssistantCardTypeEnum.ORDER_LIST.getValue());
            listDTO.setItems(CollUtil.emptyIfNull(orderListDTO.getList()).stream()
                    .limit(5)
                    .map(this::toOrderSummary)
                    .toList());
            return GsonUtils.toJson(listDTO);
        });
    }

    @Tool("查询当前执行身份的已购套餐，最多返回 5 条。")
    public String studyRoomListPackages() {
        return this.safe("studyRoomListPackages", () -> {
            StudyRoomUserPackageListClientRespDTO packageListDTO = packageService.userPackageList();
            CheckUtils.throwIfNull(packageListDTO, "未获取到已购套餐数据");
            StudyRoomAiAssistantUserPackageListDTO listDTO = new StudyRoomAiAssistantUserPackageListDTO();
            listDTO.setCardType(StudyRoomAiAssistantCardTypeEnum.USER_PACKAGE_LIST.getValue());
            listDTO.setItems(CollUtil.emptyIfNull(packageListDTO.getList()).stream()
                    .limit(5)
                    .map(this::toPackageSummary)
                    .toList());
            return GsonUtils.toJson(listDTO);
        });
    }

    @Tool("生成订单草稿。只做实时核验，不会真正下单；用户必须在页面上点击「确认下单」才会创建订单。")
    public String studyRoomPrepareOrderDraft(
            @P("套餐 ID") Long packageId,
            @P("门店 ID") Long venueId,
            @P("购买数量，默认 1") Integer purchaseNum) {
        return this.safe("studyRoomPrepareOrderDraft", () -> {
            Long chatId = this.currentChatId();
            this.checkDraftChat(chatId);
            StudyRoomAiAssistantOrderDraftReqDTO reqDTO = new StudyRoomAiAssistantOrderDraftReqDTO();
            reqDTO.setPackageId(packageId);
            reqDTO.setVenueId(venueId);
            reqDTO.setPurchaseNum(purchaseNum);
            reqDTO.setChatId(chatId);
            return GsonUtils.toJson(draftService.create(this.currentUid(), reqDTO));
        });
    }

    /**
     * 只有「AI 套餐助手」页面创建的会话才允许生成订单草稿；通用 AI Chat 页没有确认卡片，不应产生草稿。
     */
    private void checkDraftChat(Long chatId) {
        CheckUtils.throwIfNull(chatId, "请在「AI 套餐助手」页面生成订单草稿");
        CheckUtils.throwIf(!aiService.isAssistantChat(chatId), "请在「AI 套餐助手」页面生成订单草稿");
    }

    private Long currentUid() {
        Long userId = eruptUserService.getCurrentUid();
        CheckUtils.throwIfNull(userId, "未登录");
        return userId;
    }

    private Long currentChatId() {
        MetaContext metaContext = MetaContext.get();
        if (Objects.isNull(metaContext) || Objects.isNull(metaContext.getVars())) {
            return null;
        }
        return Convert.toLong(metaContext.getVars().get(AiConst.VAR_CHAT_ID));
    }

    private StudyRoomAiAssistantPackageItemDTO toPackageItem(StudyRoomPackageCatalogInfoDTO catalogDTO) {
        StudyRoomAiAssistantPackageItemDTO itemDTO = new StudyRoomAiAssistantPackageItemDTO();
        itemDTO.setPackageId(catalogDTO.getPackageId());
        itemDTO.setPackageName(catalogDTO.getPackageName());
        itemDTO.setPackageType(catalogDTO.getPackageType());
        itemDTO.setPackageTypeStr(catalogDTO.getPackageTypeStr());
        itemDTO.setConsumeUseNumDesc(catalogDTO.getConsumeUseNumDesc());
        itemDTO.setPrice(catalogDTO.getPrice());
        itemDTO.setOriginalPrice(catalogDTO.getOriginalPrice());
        itemDTO.setPriceHour(catalogDTO.getPriceHour());
        itemDTO.setMaxPerBuyNum(catalogDTO.getMaxPerBuyNum());
        itemDTO.setVenues(this.toVenueDTOs(catalogDTO.getVenueList()));
        return itemDTO;
    }

    private Comparator<StudyRoomAiAssistantPackageItemDTO> packageComparator(String sortBy) {
        Comparator<StudyRoomAiAssistantPackageItemDTO> priceComparator =
                Comparator.comparing(StudyRoomAiAssistantPackageItemDTO::getPrice, Comparator.nullsLast(BigDecimal::compareTo));
        if ("PRICE".equalsIgnoreCase(sortBy)) {
            return priceComparator;
        }
        return Comparator.comparing(StudyRoomAiAssistantPackageItemDTO::getPriceHour, Comparator.nullsLast(BigDecimal::compareTo))
                .thenComparing(priceComparator);
    }

    private List<StudyRoomAiAssistantVenueDTO> toVenueDTOs(List<StudyRoomPackageCatalogVenueDTO> venueList) {
        return CollUtil.emptyIfNull(venueList).stream()
                .map(venue -> {
                    StudyRoomAiAssistantVenueDTO venueDTO = new StudyRoomAiAssistantVenueDTO();
                    venueDTO.setVenueId(venue.getVenueId());
                    venueDTO.setVenueName(venue.getVenueName());
                    return venueDTO;
                })
                .toList();
    }

    private List<StudyRoomAiAssistantVenueDTO> toRealtimeVenueDTOs(List<StudyRoomPackageVenueClientRespDTO> venueList) {
        return CollUtil.emptyIfNull(venueList).stream()
                .map(venue -> {
                    StudyRoomAiAssistantVenueDTO venueDTO = new StudyRoomAiAssistantVenueDTO();
                    venueDTO.setVenueId(venue.getId());
                    venueDTO.setVenueName(venue.getVenueName());
                    venueDTO.setVenueAddress(venue.getVenueAddress());
                    return venueDTO;
                })
                .toList();
    }

    private StudyRoomAiAssistantOrderSummaryDTO toOrderSummary(StudyRoomUserOrderClientRespDTO orderDTO) {
        StudyRoomAiAssistantOrderSummaryDTO summaryDTO = new StudyRoomAiAssistantOrderSummaryDTO();
        summaryDTO.setId(orderDTO.getId());
        summaryDTO.setOrderNumber(orderDTO.getOrderNumber());
        summaryDTO.setPackageName(orderDTO.getPackageName());
        summaryDTO.setPayPrice(orderDTO.getPayPrice());
        summaryDTO.setPayStateStr(orderDTO.getPayStateStr());
        summaryDTO.setCreateTimeStr(orderDTO.getCreateTimeStr());
        return summaryDTO;
    }

    private StudyRoomAiAssistantUserPackageSummaryDTO toPackageSummary(StudyRoomUserPackageItemClientRespDTO packageDTO) {
        StudyRoomAiAssistantUserPackageSummaryDTO summaryDTO = new StudyRoomAiAssistantUserPackageSummaryDTO();
        summaryDTO.setPackageName(packageDTO.getPackageName());
        summaryDTO.setRestNum(packageDTO.getRestNum());
        summaryDTO.setRestTimeStr(packageDTO.getRestTimeStr());
        summaryDTO.setUseExpiryDate(packageDTO.getUseExpiryDate());
        summaryDTO.setShowStatusDesc(packageDTO.getShowStatusDesc());
        return summaryDTO;
    }

    private String safe(String toolName, Supplier<String> supplier) {
        try {
            return supplier.get();
        } catch (Exception e) {
            log.warn("AI 工具 {} 执行失败，message={}", toolName, e.getMessage());
            StudyRoomAiAssistantErrorDTO errorDTO = new StudyRoomAiAssistantErrorDTO();
            errorDTO.setCardType(StudyRoomAiAssistantCardTypeEnum.ERROR.getValue());
            errorDTO.setMessage(StrUtil.blankToDefault(e.getMessage(), "工具执行失败，请稍后重试"));
            return GsonUtils.toJson(errorDTO);
        }
    }
}
