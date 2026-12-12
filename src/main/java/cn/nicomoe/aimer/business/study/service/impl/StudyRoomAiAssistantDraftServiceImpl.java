package cn.nicomoe.aimer.business.study.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.convert.Convert;
import cn.hutool.core.util.StrUtil;
import cn.hutool.jwt.JWTUtil;
import cn.nicomoe.aimer.business.study.constant.StudyRoomCacheConstants;
import cn.nicomoe.aimer.business.study.model.bo.StudyRoomAiAssistantOrderDraftBO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAiAssistantConfirmReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAiAssistantDraftStatusDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAiAssistantOrderDraftCardDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAiAssistantOrderDraftReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAiAssistantOrderResultDTO;
import cn.nicomoe.aimer.business.study.service.StudyRoomAiAssistantDraftService;
import cn.nicomoe.aimer.business.study.enums.StudyRoomAiAssistantCardTypeEnum;
import cn.nicomoe.aimer.business.study.enums.StudyRoomAiAssistantDraftStatusEnum;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyOrderClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserConfigDTO;
import cn.nicomoe.aimer.business.study.model.entity.StudyRoomTokenRecordDO;
import cn.nicomoe.aimer.business.study.repository.StudyRoomTokenRecordRepository;
import cn.nicomoe.aimer.business.study.service.StudyRoomUserSettingService;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyV2PackageConfirmClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyV2PackageDetailClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomPackageCatalogInfoDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomPackageVenueClientRespDTO;
import cn.nicomoe.aimer.business.study.service.StudyRoomOrderService;
import cn.nicomoe.aimer.business.study.service.StudyRoomPackageCatalogService;
import cn.nicomoe.aimer.business.study.service.StudyRoomPackageService;
import cn.nicomoe.aimer.util.GsonUtils;
import cn.nicomoe.aimer.util.MapstructUtils;
import cn.nicomoe.aimer.util.RedisCacheUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class StudyRoomAiAssistantDraftServiceImpl implements StudyRoomAiAssistantDraftService {

    private final StudyRoomUserSettingService settingService;
    private final StudyRoomTokenRecordRepository tokenRecordRepository;
    private final StudyRoomPackageCatalogService catalogService;
    private final StudyRoomPackageService packageService;
    private final StudyRoomOrderService orderService;

    @Override
    public StudyRoomAiAssistantOrderDraftCardDTO create(Long userId, StudyRoomAiAssistantOrderDraftReqDTO req) {
        Long packageId = req.getPackageId();
        Long venueId = req.getVenueId();
        int purchaseNum = Objects.isNull(req.getPurchaseNum()) || req.getPurchaseNum() < 1 ? 1 : req.getPurchaseNum();
        StudyRoomPackageCatalogInfoDTO catalogDTO = catalogService.get(packageId);
        StudyRoomBuyV2PackageDetailClientRespDTO detailDTO = packageService.buyV2PackageDetail(packageId);
        String venueName = CollUtil.emptyIfNull(detailDTO.getVenueList()).stream()
                .filter(venue -> Objects.equals(venue.getId(), venueId))
                .map(StudyRoomPackageVenueClientRespDTO::getVenueName)
                .findFirst()
                .orElse(null);
        BigDecimal unitPrice = Objects.nonNull(detailDTO.getPackageAccountPriceYuan())
                ? detailDTO.getPackageAccountPriceYuan() : catalogDTO.getPrice();
        BigDecimal totalPrice = unitPrice.multiply(BigDecimal.valueOf(purchaseNum));

        String draftId = UUID.randomUUID().toString().replace("-", "");
        String confirmToken = UUID.randomUUID().toString().replace("-", "");

        StudyRoomAiAssistantOrderDraftBO draftBO = new StudyRoomAiAssistantOrderDraftBO();
        draftBO.setUserId(userId);
        draftBO.setDraftId(draftId);
        draftBO.setConfirmToken(confirmToken);
        draftBO.setChatId(req.getChatId());
        draftBO.setPackageId(packageId);
        draftBO.setPackageName(StrUtil.blankToDefault(detailDTO.getPackageName(),
                StrUtil.blankToDefault(catalogDTO.getPackageName(), "套餐 " + packageId)));
        draftBO.setPackageType(Objects.nonNull(detailDTO.getPackageType())
                ? detailDTO.getPackageType() : catalogDTO.getPackageType());
        draftBO.setVenueId(venueId);
        draftBO.setVenueName(venueName);
        draftBO.setPurchaseNum(purchaseNum);
        draftBO.setUnitPrice(unitPrice);
        draftBO.setTotalPrice(totalPrice);
        StudyRoomUserConfigDTO config = settingService.get(userId);
        String token = Objects.isNull(config) ? null : config.getToken();
        Long studyRoomUserId = this.parseTokenUserId(token);
        StudyRoomTokenRecordDO tokenRecord = Objects.isNull(studyRoomUserId)
                ? null : tokenRecordRepository.findByUserId(studyRoomUserId);
        draftBO.setIdentityName(Objects.isNull(tokenRecord) ? "当前账号"
                : StrUtil.blankToDefault(tokenRecord.getUserName(), "当前账号"));
        draftBO.setIdentityMobile(Objects.isNull(tokenRecord) ? null : tokenRecord.getMobile());
        draftBO.setIdentityFingerprint(token);
        draftBO.setIdentityAppid(Objects.isNull(config) ? null : config.getAppid());
        RedisCacheUtils.Strings.set(StudyRoomCacheConstants.Cache.AI_ASSISTANT_ORDER_DRAFT + userId + ":" + draftId,
                GsonUtils.toJson(draftBO));
        log.info("AI 订单草稿已生成，userId={}，packageId={}，venueId={}，purchaseNum={}",
                draftBO.getUserId(), packageId, venueId, purchaseNum);
        StudyRoomAiAssistantOrderDraftCardDTO cardDTO =
                MapstructUtils.convert(draftBO, StudyRoomAiAssistantOrderDraftCardDTO.class);
        cardDTO.setCardType(StudyRoomAiAssistantCardTypeEnum.ORDER_DRAFT.getValue());
        return cardDTO;
    }

    @Override
    public StudyRoomAiAssistantDraftStatusDTO status(Long userId, String draftId) {
        String resultJson = RedisCacheUtils.Strings.get(
                StudyRoomCacheConstants.Cache.AI_ASSISTANT_ORDER_RESULT + userId + ":" + draftId);
        StudyRoomAiAssistantOrderResultDTO resultDTO = StrUtil.isBlank(resultJson)
                ? null : GsonUtils.fromJson(resultJson, StudyRoomAiAssistantOrderResultDTO.class);
        StudyRoomAiAssistantDraftStatusDTO statusDTO = new StudyRoomAiAssistantDraftStatusDTO();
        if (Objects.nonNull(resultDTO)) {
            statusDTO.setStatus(StudyRoomAiAssistantDraftStatusEnum.CONFIRMED.getValue());
            statusDTO.setOrder(resultDTO);
            return statusDTO;
        }
        String draftJson = RedisCacheUtils.Strings.get(
                StudyRoomCacheConstants.Cache.AI_ASSISTANT_ORDER_DRAFT + userId + ":" + draftId);
        StudyRoomAiAssistantOrderDraftBO draftBO = StrUtil.isBlank(draftJson)
                ? null : GsonUtils.fromJson(draftJson, StudyRoomAiAssistantOrderDraftBO.class);
        StudyRoomUserConfigDTO config = settingService.get(userId);
        String token = Objects.isNull(config) ? null : config.getToken();
        if (Objects.isNull(draftBO)
                || !Objects.equals(draftBO.getIdentityFingerprint(), token)
                || !Objects.equals(draftBO.getIdentityAppid(), Objects.isNull(config) ? null : config.getAppid())) {
            statusDTO.setStatus(StudyRoomAiAssistantDraftStatusEnum.EXPIRED.getValue());
            return statusDTO;
        }
        statusDTO.setStatus(StudyRoomAiAssistantDraftStatusEnum.VALID.getValue());
        return statusDTO;
    }

    @Override
    public StudyRoomAiAssistantOrderResultDTO confirm(Long userId, StudyRoomAiAssistantConfirmReqDTO req) {
        String draftId = req.getDraftId();
        String resultJson = RedisCacheUtils.Strings.get(
                StudyRoomCacheConstants.Cache.AI_ASSISTANT_ORDER_RESULT + userId + ":" + draftId);
        StudyRoomAiAssistantOrderResultDTO resultDTO = StrUtil.isBlank(resultJson)
                ? null : GsonUtils.fromJson(resultJson, StudyRoomAiAssistantOrderResultDTO.class);
        if (Objects.nonNull(resultDTO)) {
            return resultDTO;
        }
        String draftJson = RedisCacheUtils.Strings.get(
                StudyRoomCacheConstants.Cache.AI_ASSISTANT_ORDER_DRAFT + userId + ":" + draftId);
        StudyRoomAiAssistantOrderDraftBO draftBO = StrUtil.isBlank(draftJson)
                ? null : GsonUtils.fromJson(draftJson, StudyRoomAiAssistantOrderDraftBO.class);

        StudyRoomBuyV2PackageConfirmClientReqDTO form = new StudyRoomBuyV2PackageConfirmClientReqDTO();
        form.setPackageId(draftBO.getPackageId());
        form.setVenueId(draftBO.getVenueId());
        form.setPurchaseNum(draftBO.getPurchaseNum());
        form.setPackageType(draftBO.getPackageType());
        form.setPackageName(draftBO.getPackageName());
        StudyRoomBuyOrderClientRespDTO orderDTO = orderService.buyV2PackageConfirm(draftBO.getUserId(), form);

        StudyRoomAiAssistantOrderResultDTO confirmedResult = new StudyRoomAiAssistantOrderResultDTO();
        confirmedResult.setId(orderDTO.getId());
        confirmedResult.setUserOrderId(orderDTO.getUserOrderId());
        confirmedResult.setOrderId(orderDTO.getOrderId());
        confirmedResult.setOrderNumber(orderDTO.getOrderNumber());
        confirmedResult.setPackageName(orderDTO.getPackageName());
        confirmedResult.setPayPrice(orderDTO.getPayPrice());

        RedisCacheUtils.Strings.set(StudyRoomCacheConstants.Cache.AI_ASSISTANT_ORDER_RESULT + userId + ":" + draftId,
                GsonUtils.toJson(confirmedResult));
        RedisCacheUtils.Keys.delete(StudyRoomCacheConstants.Cache.AI_ASSISTANT_ORDER_DRAFT + userId + ":" + draftId);
        log.info("AI 订单确认成功，userId={}，draftId={}，orderNumber={}", userId, draftId,
                confirmedResult.getOrderNumber());
        return confirmedResult;
    }

    /**
     * 解析 token 中的自习室用户 ID（JWT 的 userid 声明）；token 为空或格式不合法时返回 null。
     */
    private Long parseTokenUserId(String token) {
        if (StrUtil.isBlank(token)) {
            return null;
        }
        try {
            return Convert.toLong(JWTUtil.parseToken(token).getPayload("userid"));
        } catch (Exception e) {
            log.debug("自习室 token 解析失败，message={}", e.getMessage());
            return null;
        }
    }

}
