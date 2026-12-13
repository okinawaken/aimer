package cn.nicomoe.aimer.business.study.config.tool;

import cn.hutool.core.collection.CollUtil;
import cn.nicomoe.aimer.business.study.enums.StudyRoomAiAssistantCardTypeEnum;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAiAssistantErrorDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAiAssistantOrderListDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAiAssistantOrderSummaryDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAiAssistantPackageDetailDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAiAssistantPackageItemDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAiAssistantPackageListDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAiAssistantUserPackageListDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAiAssistantUserPackageSummaryDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAiAssistantVenueAreaDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAiAssistantVenueDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyV2PackageDetailClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomPackageCatalogFilterOptionsDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomPackageCatalogInfoDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserOrderListClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserPackageListClientRespDTO;
import cn.nicomoe.aimer.business.study.model.query.StudyRoomPackageCatalogQuery;
import cn.nicomoe.aimer.business.study.service.StudyRoomPackageCatalogService;
import cn.nicomoe.aimer.business.study.service.client.StudyRoomPackageClientService;
import cn.nicomoe.aimer.model.dto.PageResultDTO;
import cn.nicomoe.aimer.util.GsonUtils;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import xyz.erupt.annotation.ai.AiToolbox;
import xyz.erupt.core.view.Page;

import java.util.List;
import java.util.function.Supplier;

/**
 * AI 套餐助手工具集：只读查询。
 * 工具结果统一返回 JSON 字符串；预期内的失败返回错误卡片（{@code cardType=0}），让模型向用户解释。
 */
@AiToolbox
@Component
@RequiredArgsConstructor
public class StudyRoomAiAssistantTools {

    private final StudyRoomPackageClientService packageClientService;
    private final StudyRoomPackageCatalogService packageCatalogService;

    @Tool(value = "获取套餐类型、门店及座位区域筛选项")
    public String studyRoomListFilterOptions() {
        return this.safe(() -> {
            StudyRoomPackageCatalogQuery query = new StudyRoomPackageCatalogQuery();
            StudyRoomPackageCatalogFilterOptionsDTO filterOptionsDTO = packageCatalogService.getFilterOptions(query);
            return GsonUtils.toJson(filterOptionsDTO);
        });
    }

    @Tool(value = "查询套餐列表")
    public String studyRoomSearchPackages(@P(value = "查询条件对象") StudyRoomPackageCatalogQuery query) {
        return this.safe(() -> {
            Page page = new Page(1, 20);
            PageResultDTO<StudyRoomPackageCatalogInfoDTO> pageResult = packageCatalogService.page(page, query);

            List<StudyRoomAiAssistantPackageItemDTO> items = CollUtil.emptyIfNull(pageResult.getRows()).stream()
                    .map(catalogInfoDTO -> {
                        List<StudyRoomAiAssistantVenueDTO> venueDTOList = CollUtil.emptyIfNull(catalogInfoDTO.getVenueList()).stream()
                                .map(dto -> {
                                    StudyRoomAiAssistantVenueDTO venueDTO = new StudyRoomAiAssistantVenueDTO();
                                    venueDTO.setVenueId(dto.getVenueId());
                                    venueDTO.setVenueName(dto.getVenueName());
                                    return venueDTO;
                                })
                                .toList();

                        StudyRoomAiAssistantPackageItemDTO packageItemDTO = new StudyRoomAiAssistantPackageItemDTO();
                        packageItemDTO.setPackageId(catalogInfoDTO.getPackageId());
                        packageItemDTO.setPackageName(catalogInfoDTO.getPackageName());
                        packageItemDTO.setPackageType(catalogInfoDTO.getPackageType());
                        packageItemDTO.setPackageTypeStr(catalogInfoDTO.getPackageTypeStr());
                        packageItemDTO.setConsumeUseNumDesc(catalogInfoDTO.getConsumeUseNumDesc());
                        packageItemDTO.setTotalHours(catalogInfoDTO.getTotalHours());
                        packageItemDTO.setPrice(catalogInfoDTO.getPrice());
                        packageItemDTO.setOriginalPrice(catalogInfoDTO.getOriginalPrice());
                        packageItemDTO.setMaxPerBuyNum(catalogInfoDTO.getMaxPerBuyNum());
                        packageItemDTO.setVenues(venueDTOList);
                        return packageItemDTO;
                    })
                    .toList();

            StudyRoomAiAssistantPackageListDTO listDTO = new StudyRoomAiAssistantPackageListDTO();
            listDTO.setCardType(StudyRoomAiAssistantCardTypeEnum.PACKAGE_LIST.getValue());
            listDTO.setTotal(pageResult.getTotal());
            listDTO.setItems(items);
            return GsonUtils.toJson(listDTO);
        });
    }

    @Tool(value = "查询套餐详情")
    public String studyRoomPackageDetail(@P(value = "套餐 ID") Long packageId) {
        return this.safe(() -> {
            StudyRoomBuyV2PackageDetailClientRespDTO packageDetailClientRespDTO = packageClientService.buyV2PackageDetail(packageId);
            List<StudyRoomAiAssistantVenueDTO> venues = CollUtil.emptyIfNull(packageDetailClientRespDTO.getVenueList()).stream()
                    .map(venue -> {
                        List<StudyRoomAiAssistantVenueAreaDTO> venueAreaDTOList = CollUtil.emptyIfNull(venue.getVenueAreaList()).stream()
                                .map(area -> {
                                    StudyRoomAiAssistantVenueAreaDTO areaDTO = new StudyRoomAiAssistantVenueAreaDTO();
                                    areaDTO.setAreaId(area.getId());
                                    areaDTO.setAreaName(area.getAreaName());
                                    return areaDTO;
                                })
                                .toList();

                        StudyRoomAiAssistantVenueDTO venueDTO = new StudyRoomAiAssistantVenueDTO();
                        venueDTO.setVenueId(venue.getId());
                        venueDTO.setVenueName(venue.getVenueName());
                        venueDTO.setVenueAddress(venue.getVenueAddress());
                        venueDTO.setVenueAreaList(venueAreaDTOList);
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

    @Tool(value = "查询当前账号已购的订单")
    public String studyRoomListOrders() {
        return this.safe(() -> {
            StudyRoomUserOrderListClientRespDTO orderListDTO = packageClientService.userOrderList();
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

    @Tool(value = "查询当前账号已购的套餐")
    public String studyRoomListMyPackages() {
        return this.safe(() -> {
            StudyRoomUserPackageListClientRespDTO packageListDTO = packageClientService.userPackageList();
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
