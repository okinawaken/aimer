package cn.nicomoe.aimer.business.study.controller;

import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAiAssistantConfirmReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAiAssistantDraftStatusDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAiAssistantOrderDraftCardDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAiAssistantOrderDraftReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAiAssistantOrderResultDTO;
import cn.nicomoe.aimer.business.study.model.vo.StudyRoomAiAssistantDraftStatusVO;
import cn.nicomoe.aimer.business.study.model.vo.StudyRoomAiAssistantOrderDraftCardVO;
import cn.nicomoe.aimer.business.study.model.vo.StudyRoomAiAssistantOrderResultVO;
import cn.nicomoe.aimer.business.study.service.StudyRoomAiAssistantDraftService;
import cn.nicomoe.aimer.util.MapstructUtils;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import xyz.erupt.core.annotation.EruptRouter;
import xyz.erupt.core.constant.EruptRestPath;
import xyz.erupt.core.view.R;
import xyz.erupt.upms.service.EruptUserService;

/**
 * AI 套餐助手：订单草稿状态查询与确认。
 */
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping(value = EruptRestPath.ERUPT_API + "/business/study/ai-assistant")
public class StudyRoomAiAssistantController {

    private final EruptUserService eruptUserService;
    private final StudyRoomAiAssistantDraftService aiAssistantDraftService;

    /**
     * 卡片直接下单：按用户选定的套餐、门店与数量生成待确认草稿。
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @PostMapping(value = "/order/draft")
    public R<StudyRoomAiAssistantOrderDraftCardVO> createDraft(@Valid @RequestBody StudyRoomAiAssistantOrderDraftReqDTO req) {
        Long currentUid = eruptUserService.getCurrentUid();
        StudyRoomAiAssistantOrderDraftCardDTO cardDTO = aiAssistantDraftService.create(currentUid, req);
        StudyRoomAiAssistantOrderDraftCardVO cardVO = MapstructUtils.convert(cardDTO, StudyRoomAiAssistantOrderDraftCardVO.class);
        return R.ok(cardVO);
    }

    /**
     * 查询订单草稿状态。
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @GetMapping(value = "/order/draft/{draftId}")
    public R<StudyRoomAiAssistantDraftStatusVO> draftStatus(@PathVariable(value = "draftId") String draftId) {
        Long currentUid = eruptUserService.getCurrentUid();
        StudyRoomAiAssistantDraftStatusDTO draftStatusDTO = aiAssistantDraftService.status(currentUid, draftId);
        StudyRoomAiAssistantDraftStatusVO draftStatusVO = MapstructUtils.convert(draftStatusDTO, StudyRoomAiAssistantDraftStatusVO.class);
        return R.ok(draftStatusVO);
    }

    /**
     * 用户点击确认后重新核价并创建订单。
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @PostMapping(value = "/order/confirm")
    public R<StudyRoomAiAssistantOrderResultVO> confirm(@Valid @RequestBody StudyRoomAiAssistantConfirmReqDTO req) {
        Long currentUid = eruptUserService.getCurrentUid();
        StudyRoomAiAssistantOrderResultDTO orderResultDTO = aiAssistantDraftService.confirm(currentUid, req);
        StudyRoomAiAssistantOrderResultVO orderResultVO = MapstructUtils.convert(orderResultDTO, StudyRoomAiAssistantOrderResultVO.class);
        return R.ok(orderResultVO);
    }
}
