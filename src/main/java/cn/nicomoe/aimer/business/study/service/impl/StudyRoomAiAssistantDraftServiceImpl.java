package cn.nicomoe.aimer.business.study.service.impl;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.DigestUtil;
import cn.nicomoe.aimer.business.study.constant.StudyRoomCacheConstants;
import cn.nicomoe.aimer.business.study.enums.StudyRoomAiAssistantCardTypeEnum;
import cn.nicomoe.aimer.business.study.enums.StudyRoomAiAssistantDraftStatusEnum;
import cn.nicomoe.aimer.business.study.model.bo.StudyRoomAiAssistantOrderDraftBO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAiAssistantConfirmReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAiAssistantDraftStatusDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAiAssistantOrderDraftCardDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAiAssistantOrderDraftReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAiAssistantOrderResultDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyOrderClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyV2PackageConfirmClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyV2PackageDetailClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserConfigDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomVenueClientRespDTO;
import cn.nicomoe.aimer.business.study.service.StudyRoomAiAssistantDraftService;
import cn.nicomoe.aimer.business.study.service.StudyRoomOrderService;
import cn.nicomoe.aimer.business.study.service.client.StudyRoomPackageClientService;
import cn.nicomoe.aimer.business.study.service.StudyRoomUserSettingService;
import cn.nicomoe.aimer.business.study.service.client.StudyRoomVenueClientService;
import cn.nicomoe.aimer.util.CheckUtils;
import cn.nicomoe.aimer.util.MapstructUtils;
import cn.nicomoe.aimer.util.RedisCacheUtils;
import cn.nicomoe.aimer.util.RedisLockUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class StudyRoomAiAssistantDraftServiceImpl implements StudyRoomAiAssistantDraftService {

    private final StudyRoomVenueClientService venueClientService;
    private final StudyRoomOrderService orderService;
    private final StudyRoomPackageClientService packageClientService;
    private final StudyRoomUserSettingService settingService;

    @Override
    public StudyRoomAiAssistantOrderDraftCardDTO create(Long userId, StudyRoomAiAssistantOrderDraftReqDTO req) {
        StudyRoomUserConfigDTO userConfigDTO = settingService.get(userId);
        StudyRoomVenueClientRespDTO venueClientRespDTO = venueClientService.reserveVenueDetail(req.getVenueId());
        StudyRoomBuyV2PackageDetailClientRespDTO packageDetailClientRespDTO = packageClientService.buyV2PackageDetail(req.getPackageId());

        String draftId = IdUtil.getSnowflakeNextIdStr();
        StudyRoomAiAssistantOrderDraftBO draftBO = new StudyRoomAiAssistantOrderDraftBO();
        draftBO.setDraftId(draftId);
        draftBO.setPackageId(req.getPackageId());
        draftBO.setPackageName(packageDetailClientRespDTO.getPackageName());
        draftBO.setPackageType(packageDetailClientRespDTO.getPackageType());
        draftBO.setVenueId(req.getVenueId());
        draftBO.setVenueName(venueClientRespDTO.getVenueName());
        draftBO.setPurchaseNum(req.getPurchaseNum());
        draftBO.setUnitPrice(packageDetailClientRespDTO.getPackageAccountPriceYuan());
        draftBO.setTotalPrice(packageDetailClientRespDTO.getPackageAccountPriceYuan().multiply(BigDecimal.valueOf(req.getPurchaseNum())));
        draftBO.setFingerprint(DigestUtil.sha256Hex(userConfigDTO.getToken() + ":" + userConfigDTO.getAppid()));
        RedisCacheUtils.Strings.set(StudyRoomCacheConstants.Cache.aiAssistantOrderDraft(userId, draftId), draftBO);

        StudyRoomAiAssistantOrderDraftCardDTO cardDTO = MapstructUtils.convert(draftBO, StudyRoomAiAssistantOrderDraftCardDTO.class);
        cardDTO.setCardType(StudyRoomAiAssistantCardTypeEnum.ORDER_DRAFT.getValue());
        return cardDTO;
    }

    @Override
    public StudyRoomAiAssistantDraftStatusDTO status(Long userId, String draftId) {
        StudyRoomAiAssistantDraftStatusDTO draftStatusDTO = new StudyRoomAiAssistantDraftStatusDTO();
        StudyRoomAiAssistantOrderResultDTO existOrderResultDTO = RedisCacheUtils.Strings.get(StudyRoomCacheConstants.Cache.aiAssistantOrderResult(userId, draftId));
        if (Objects.nonNull(existOrderResultDTO)) {
            draftStatusDTO.setStatus(StudyRoomAiAssistantDraftStatusEnum.CONFIRMED.getValue());
            draftStatusDTO.setOrder(existOrderResultDTO);
            return draftStatusDTO;
        }
        StudyRoomAiAssistantOrderDraftBO existOrderDraftBO = RedisCacheUtils.Strings.get(StudyRoomCacheConstants.Cache.aiAssistantOrderDraft(userId, draftId));
        if (Objects.isNull(existOrderDraftBO)) {
            draftStatusDTO.setStatus(StudyRoomAiAssistantDraftStatusEnum.EXPIRED.getValue());
            return draftStatusDTO;
        }
        StudyRoomUserConfigDTO userConfigDTO = settingService.get(userId);
        String fingerprint = DigestUtil.sha256Hex(userConfigDTO.getToken() + ":" + userConfigDTO.getAppid());
        if (!StrUtil.equals(existOrderDraftBO.getFingerprint(), fingerprint)) {
            draftStatusDTO.setStatus(StudyRoomAiAssistantDraftStatusEnum.EXPIRED.getValue());
            return draftStatusDTO;
        }
        draftStatusDTO.setStatus(StudyRoomAiAssistantDraftStatusEnum.VALID.getValue());
        return draftStatusDTO;
    }

    @Override
    public StudyRoomAiAssistantOrderResultDTO confirm(Long userId, StudyRoomAiAssistantConfirmReqDTO req) {
        String lockKey = StudyRoomCacheConstants.Lock.aiAssistantOrderConfirm(userId, req.getDraftId());
        if (!RedisLockUtils.Locks.tryLockWithWatchdog(lockKey)) {
            StudyRoomAiAssistantOrderResultDTO existOrderResultDTO = RedisCacheUtils.Strings.get(StudyRoomCacheConstants.Cache.aiAssistantOrderResult(userId, req.getDraftId()));
            CheckUtils.throwIfNull(existOrderResultDTO, "订单正在处理中，请勿重复提交");
            return existOrderResultDTO;
        }
        try {
            StudyRoomAiAssistantOrderResultDTO existOrderResultDTO = RedisCacheUtils.Strings.get(StudyRoomCacheConstants.Cache.aiAssistantOrderResult(userId, req.getDraftId()));
            if (Objects.nonNull(existOrderResultDTO)) {
                return existOrderResultDTO;
            }
            StudyRoomAiAssistantOrderDraftBO existOrderDraftBO = RedisCacheUtils.Strings.get(StudyRoomCacheConstants.Cache.aiAssistantOrderDraft(userId, req.getDraftId()));
            CheckUtils.throwIfNull(existOrderDraftBO, "订单草稿已过期，请重新生成");
            StudyRoomUserConfigDTO userConfigDTO = settingService.get(userId);
            String fingerprint = DigestUtil.sha256Hex(userConfigDTO.getToken() + ":" + userConfigDTO.getAppid());
            CheckUtils.throwIf(!StrUtil.equals(existOrderDraftBO.getFingerprint(), fingerprint), "执行身份已变化，请重新生成订单草稿");
            StudyRoomBuyV2PackageConfirmClientReqDTO packageConfirmClientReqDTO = MapstructUtils.convert(existOrderDraftBO, StudyRoomBuyV2PackageConfirmClientReqDTO.class);
            StudyRoomBuyOrderClientRespDTO orderClientRespDTO = orderService.buyV2PackageConfirm(userId, packageConfirmClientReqDTO);
            StudyRoomAiAssistantOrderResultDTO orderResultDTO = MapstructUtils.convert(orderClientRespDTO, StudyRoomAiAssistantOrderResultDTO.class);
            RedisCacheUtils.Strings.set(StudyRoomCacheConstants.Cache.aiAssistantOrderResult(userId, req.getDraftId()), orderResultDTO);
            RedisCacheUtils.Keys.delete(StudyRoomCacheConstants.Cache.aiAssistantOrderDraft(userId, req.getDraftId()));
            return orderResultDTO;
        } finally {
            RedisLockUtils.Locks.unlock(lockKey);
        }
    }
}
