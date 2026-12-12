package cn.nicomoe.aimer.business.study.config.tool;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.convert.Convert;
import cn.hutool.core.util.StrUtil;
import cn.nicomoe.aimer.business.study.enums.StudyRoomAiAssistantCardTypeEnum;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAiAssistantCurrentIdentityDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAiAssistantErrorDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAiAssistantIdentityCandidateDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAiAssistantIdentityCandidateListDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAiAssistantIdentityCardDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAiAssistantOrderDraftCardDTO;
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
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyV2PackageDetailClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomPackageCatalogInfoDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomTokenRecordInfoDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserConfigDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserDetailClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserOrderListClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserPackageListClientRespDTO;
import cn.nicomoe.aimer.business.study.model.query.StudyRoomPackageCatalogQuery;
import cn.nicomoe.aimer.business.study.model.query.StudyRoomTokenRecordQuery;
import cn.nicomoe.aimer.business.study.service.StudyRoomAiAssistantDraftService;
import cn.nicomoe.aimer.business.study.service.StudyRoomAiAssistantService;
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
import org.springframework.stereotype.Component;
import xyz.erupt.ai.constants.AiConst;
import xyz.erupt.annotation.ai.AiToolbox;
import xyz.erupt.core.context.MetaContext;
import xyz.erupt.core.view.Page;
import xyz.erupt.upms.service.EruptUserService;

import java.util.List;
import java.util.function.Supplier;

/**
 * AI 套餐助手工具集：只读查询 + 无副作用的草稿/身份切换卡生成。
 * 工具结果统一返回 JSON 字符串；预期内的失败返回错误卡片（{@code cardType=0}），让模型向用户解释。
 */
@AiToolbox
@Component
@RequiredArgsConstructor
public class StudyRoomAiAssistantTools {

    private final StudyRoomAiAssistantService aiAssistantService;
    private final StudyRoomAiAssistantDraftService aiAssistantDraftService;
    private final StudyRoomPackageCatalogService packageCatalogService;
    private final StudyRoomPackageService packageService;
    private final StudyRoomTokenRecordService tokenRecordService;
    private final StudyRoomUserSettingService userSettingService;
    private final StudyRoomUserService userService;
    private final EruptUserService eruptUserService;

    @Tool(value = "搜索自习室套餐。返回本地套餐库的上架套餐。query 为查询条件对象：packageName 套餐名称模糊匹配、consumeUseNumDesc 可用时长精确匹配、packageType 套餐类型编码列表、venueId 门店 ID、venueAreaId 座位区域 ID 列表；onSale 为在售状态筛选，0 在售、1 不在售，不传则不限定在售状态。最多返回 10 条。每个套餐带有 consumeUseNumDesc 原始时长文案，需要判断时长时由你自行理解该文案；价格是本地快照，生成订单草稿时会再次实时核验。")
    public String studyRoomSearchPackages(@P(value = "查询条件对象") StudyRoomPackageCatalogQuery query) {
        return this.safe(() -> {
            PageResultDTO<StudyRoomPackageCatalogInfoDTO> pageResult = packageCatalogService.page(new Page(1, 10), query);

            List<StudyRoomAiAssistantPackageItemDTO> items = CollUtil.emptyIfNull(pageResult.getRows()).stream()
                    .map(catalogDTO -> {
                        List<StudyRoomAiAssistantVenueDTO> venues = CollUtil.emptyIfNull(catalogDTO.getVenueList()).stream()
                                .map(venue -> {
                                    StudyRoomAiAssistantVenueDTO venueDTO = new StudyRoomAiAssistantVenueDTO();
                                    venueDTO.setVenueId(venue.getVenueId());
                                    venueDTO.setVenueName(venue.getVenueName());
                                    return venueDTO;
                                })
                                .toList();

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
                        itemDTO.setVenues(venues);
                        return itemDTO;
                    })
                    .toList();

            StudyRoomAiAssistantPackageListDTO listDTO = new StudyRoomAiAssistantPackageListDTO();
            listDTO.setCardType(StudyRoomAiAssistantCardTypeEnum.PACKAGE_LIST.getValue());
            listDTO.setTotal(pageResult.getTotal());
            listDTO.setItems(items);
            return GsonUtils.toJson(listDTO);
        });
    }

    @Tool(value = "查看单个套餐的详情与实时价格。会调用上游实时详情接口，失败时直接返回错误。")
    public String studyRoomPackageDetail(@P(value = "套餐 ID") Long packageId) {
        return this.safe(() -> {
            StudyRoomBuyV2PackageDetailClientRespDTO packageDetailClientRespDTO = packageService.buyV2PackageDetail(packageId);
            List<StudyRoomAiAssistantVenueDTO> venues = CollUtil.emptyIfNull(packageDetailClientRespDTO.getVenueList()).stream()
                    .map(venue -> {
                        StudyRoomAiAssistantVenueDTO venueDTO = new StudyRoomAiAssistantVenueDTO();
                        venueDTO.setVenueId(venue.getId());
                        venueDTO.setVenueName(venue.getVenueName());
                        venueDTO.setVenueAddress(venue.getVenueAddress());
                        return venueDTO;
                    })
                    .toList();

            StudyRoomAiAssistantPackageDetailDTO detailCardDTO = new StudyRoomAiAssistantPackageDetailDTO();
            detailCardDTO.setCardType(StudyRoomAiAssistantCardTypeEnum.PACKAGE_DETAIL.getValue());
            detailCardDTO.setPackageId(packageId);
            detailCardDTO.setPackageName(packageDetailClientRespDTO.getPackageName());
            detailCardDTO.setPackageType(packageDetailClientRespDTO.getPackageType());
            detailCardDTO.setPackageTypeStr(packageDetailClientRespDTO.getPackageTypeStr());
            detailCardDTO.setConsumeUseNumDesc(packageDetailClientRespDTO.getConsumeUseNumDesc());
            detailCardDTO.setValidTimeDesc(packageDetailClientRespDTO.getValidTimeDesc());
            detailCardDTO.setSettleHourDesc(packageDetailClientRespDTO.getSettleHourDesc());
            detailCardDTO.setUseAreasDesc(packageDetailClientRespDTO.getUseAreasDesc());
            detailCardDTO.setPrice(packageDetailClientRespDTO.getPackageAccountPriceYuan());
            detailCardDTO.setOriginalPrice(packageDetailClientRespDTO.getOriginalPriceYuan());
            detailCardDTO.setMaxPerBuyNum(packageDetailClientRespDTO.getMaxPerBuyNum());
            detailCardDTO.setVenues(venues);
            return GsonUtils.toJson(detailCardDTO);
        });
    }

    @Tool(value = "列出自习室门店，用于让用户选择下单门店。")
    public String studyRoomListVenues() {
        return this.safe(() -> {
            List<StudyRoomAiAssistantVenueDTO> items = CollUtil.emptyIfNull(packageCatalogService.listVenueOptions()).stream()
                    .map(venue -> {
                        StudyRoomAiAssistantVenueDTO venueDTO = new StudyRoomAiAssistantVenueDTO();
                        venueDTO.setVenueId(venue.getVenueId());
                        venueDTO.setVenueName(venue.getVenueName());
                        return venueDTO;
                    })
                    .toList();

            StudyRoomAiAssistantVenueListDTO listDTO = new StudyRoomAiAssistantVenueListDTO();
            listDTO.setCardType(StudyRoomAiAssistantCardTypeEnum.VENUE_LIST.getValue());
            listDTO.setItems(items);
            return GsonUtils.toJson(listDTO);
        });
    }

    @Tool(value = "按手机号搜索执行身份。只用于查找，不会切换身份。")
    public String studyRoomSearchIdentities(@P(value = "手机号，可为空") String mobile) {
        return this.safe(() -> {
            StudyRoomTokenRecordQuery query = new StudyRoomTokenRecordQuery();
            query.setMobile(mobile);
            PageResultDTO<StudyRoomTokenRecordInfoDTO> pageResult = tokenRecordService.page(new Page(1, 10), query);
            List<StudyRoomAiAssistantIdentityCandidateDTO> items = CollUtil.emptyIfNull(pageResult.getRows()).stream()
                    .map(recordDTO -> {
                        StudyRoomAiAssistantIdentityCandidateDTO candidateDTO = new StudyRoomAiAssistantIdentityCandidateDTO();
                        candidateDTO.setTokenRecordId(recordDTO.getId());
                        candidateDTO.setUserName(recordDTO.getUserName());
                        candidateDTO.setNickname(recordDTO.getNickname());
                        candidateDTO.setMobile(recordDTO.getMobile());
                        return candidateDTO;
                    })
                    .toList();

            StudyRoomAiAssistantIdentityCandidateListDTO listDTO = new StudyRoomAiAssistantIdentityCandidateListDTO();
            listDTO.setCardType(StudyRoomAiAssistantCardTypeEnum.IDENTITY_CANDIDATES.getValue());
            listDTO.setItems(items);
            return GsonUtils.toJson(listDTO);
        });
    }

    @Tool(value = "查看当前账号绑定的小程序执行身份。")
    public String studyRoomCurrentIdentity() {
        return this.safe(() -> {
            Long userId = eruptUserService.getCurrentUid();
            StudyRoomUserConfigDTO config = userSettingService.get(userId);

            StudyRoomAiAssistantCurrentIdentityDTO identityDTO = new StudyRoomAiAssistantCurrentIdentityDTO();
            identityDTO.setHasToken(StrUtil.isNotEmpty(config.getToken()));
            identityDTO.setAppid(config.getAppid());
            if (StrUtil.isNotEmpty(config.getToken())) {
                StudyRoomUserDetailClientRespDTO userDetail = userService.userDetail();
                identityDTO.setUserName(userDetail.getUserName());
                identityDTO.setNickname(userDetail.getNickName());
                identityDTO.setMobile(userDetail.getMobile());
            }
            return GsonUtils.toJson(identityDTO);
        });
    }

    @Tool(value = "生成切换执行身份的确认卡。不会真正切换；必须等用户在页面上点击确认，切换会持久影响该后台账号的所有页面与自动任务。")
    public String studyRoomPrepareIdentitySwitch(@P(value = "凭证记录 ID，来自身份搜索结果") Long tokenRecordId) {
        return this.safe(() -> {
            StudyRoomAiAssistantIdentityCardDTO identityCardDTO = aiAssistantService.prepareIdentitySwitch(eruptUserService.getCurrentUid(), tokenRecordId);
            return GsonUtils.toJson(identityCardDTO);
        });
    }

    @Tool(value = "查询当前执行身份的订单。")
    public String studyRoomListOrders() {
        return this.safe(() -> {
            StudyRoomUserOrderListClientRespDTO orderListDTO = packageService.userOrderList();
            List<StudyRoomAiAssistantOrderSummaryDTO> items = CollUtil.emptyIfNull(orderListDTO.getList()).stream()
                    .map(orderDTO -> {
                        StudyRoomAiAssistantOrderSummaryDTO summaryDTO = new StudyRoomAiAssistantOrderSummaryDTO();
                        summaryDTO.setId(orderDTO.getId());
                        summaryDTO.setOrderNumber(orderDTO.getOrderNumber());
                        summaryDTO.setPackageName(orderDTO.getPackageName());
                        summaryDTO.setPayPrice(orderDTO.getPayPrice());
                        summaryDTO.setPayStateStr(orderDTO.getPayStateStr());
                        summaryDTO.setCreateTimeStr(orderDTO.getCreateTimeStr());
                        return summaryDTO;
                    })
                    .toList();

            StudyRoomAiAssistantOrderListDTO listDTO = new StudyRoomAiAssistantOrderListDTO();
            listDTO.setCardType(StudyRoomAiAssistantCardTypeEnum.ORDER_LIST.getValue());
            listDTO.setItems(items);
            return GsonUtils.toJson(listDTO);
        });
    }

    @Tool(value = "查询当前执行身份的已购套餐")
    public String studyRoomListPackages() {
        return this.safe(() -> {
            StudyRoomUserPackageListClientRespDTO packageListDTO = packageService.userPackageList();
            List<StudyRoomAiAssistantUserPackageSummaryDTO> items = CollUtil.emptyIfNull(packageListDTO.getList()).stream()
                    .map(packageDTO -> {
                        StudyRoomAiAssistantUserPackageSummaryDTO summaryDTO = new StudyRoomAiAssistantUserPackageSummaryDTO();
                        summaryDTO.setPackageName(packageDTO.getPackageName());
                        summaryDTO.setRestNum(packageDTO.getRestNum());
                        summaryDTO.setRestTimeStr(packageDTO.getRestTimeStr());
                        summaryDTO.setUseExpiryDate(packageDTO.getUseExpiryDate());
                        summaryDTO.setShowStatusDesc(packageDTO.getShowStatusDesc());
                        return summaryDTO;
                    })
                    .toList();

            StudyRoomAiAssistantUserPackageListDTO userPackageListDTO = new StudyRoomAiAssistantUserPackageListDTO();
            userPackageListDTO.setCardType(StudyRoomAiAssistantCardTypeEnum.USER_PACKAGE_LIST.getValue());
            userPackageListDTO.setItems(items);
            return GsonUtils.toJson(userPackageListDTO);
        });
    }

    @Tool(value = "生成订单草稿。只做实时核验，不会真正下单；用户必须在页面上点击「确认下单」才会创建订单。")
    public String studyRoomPrepareOrderDraft(@P(value = "套餐 ID") Long packageId, @P(value = "门店 ID") Long venueId, @P(value = "购买数量") Integer purchaseNum) {
        return this.safe(() -> {
            Long chatId = Convert.toLong(MetaContext.getVars().get(AiConst.VAR_CHAT_ID));
            CheckUtils.throwIfNull(chatId, "请在「AI 套餐助手」页面生成订单草稿");
            CheckUtils.throwIf(!aiAssistantService.isAssistantChat(chatId), "请在「AI 套餐助手」页面生成订单草稿");

            StudyRoomAiAssistantOrderDraftReqDTO reqDTO = new StudyRoomAiAssistantOrderDraftReqDTO();
            reqDTO.setPackageId(packageId);
            reqDTO.setVenueId(venueId);
            reqDTO.setPurchaseNum(purchaseNum);
            reqDTO.setChatId(chatId);
            StudyRoomAiAssistantOrderDraftCardDTO orderDraftCardDTO = aiAssistantDraftService.create(eruptUserService.getCurrentUid(), reqDTO);
            return GsonUtils.toJson(orderDraftCardDTO);
        });
    }

    private String safe(Supplier<String> supplier) {
        try {
            return supplier.get();
        } catch (Exception e) {
            StudyRoomAiAssistantErrorDTO errorDTO = new StudyRoomAiAssistantErrorDTO();
            errorDTO.setCardType(StudyRoomAiAssistantCardTypeEnum.ERROR.getValue());
            errorDTO.setMessage(e.getMessage());
            return GsonUtils.toJson(errorDTO);
        }
    }
}
