package cn.nicomoe.aimer.business.study.controller.client;

import cn.nicomoe.aimer.business.study.model.dto.StudyRoomConsumeResultClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomDouYinVenueSelectClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomDouYinVerifyClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomReceiptConsumeClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomVenueSelectClientRespDTO;
import cn.nicomoe.aimer.business.study.model.vo.StudyRoomConsumeResultVO;
import cn.nicomoe.aimer.business.study.model.vo.StudyRoomDouYinVenueSelectVO;
import cn.nicomoe.aimer.business.study.model.vo.StudyRoomVenueSelectVO;
import cn.nicomoe.aimer.business.study.service.client.StudyRoomVoucherClientService;
import cn.nicomoe.aimer.util.MapstructUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import xyz.erupt.core.annotation.EruptRouter;
import xyz.erupt.core.constant.EruptRestPath;
import xyz.erupt.core.view.R;

/**
 * 自习室团购券核销域接口：美团券核销、抖音券核销、核销门店选择
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping(value = EruptRestPath.ERUPT_API + "/business/study/voucher")
public class StudyRoomVoucherClientController {

    private final StudyRoomVoucherClientService voucherClientService;

    /**
     * 美团团购券核销
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @PostMapping(value = "/receipt/consume")
    public R<StudyRoomConsumeResultVO> receiptConsume(@RequestBody StudyRoomReceiptConsumeClientReqDTO form) {
        StudyRoomConsumeResultClientRespDTO consumeResultDTO = voucherClientService.receiptConsume(form);
        StudyRoomConsumeResultVO consumeResultVO = MapstructUtils.convert(consumeResultDTO, StudyRoomConsumeResultVO.class);
        return R.ok(consumeResultVO);
    }

    /**
     * 抖音券核销
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @PostMapping(value = "/douyin/verify")
    public R<StudyRoomConsumeResultVO> douYinVerify(@RequestBody StudyRoomDouYinVerifyClientReqDTO form) {
        StudyRoomConsumeResultClientRespDTO consumeResultDTO = voucherClientService.douYinVerify(form);
        StudyRoomConsumeResultVO consumeResultVO = MapstructUtils.convert(consumeResultDTO, StudyRoomConsumeResultVO.class);
        return R.ok(consumeResultVO);
    }

    /**
     * 收银台门店列表（美团团购核销）
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @GetMapping(value = "/receipt/select")
    public R<StudyRoomVenueSelectVO> receiptVenueSelect(@RequestParam(value = "currentLng") Double currentLng, @RequestParam(value = "currentLat") Double currentLat) {
        StudyRoomVenueSelectClientRespDTO venueSelectDTO = voucherClientService.receiptVenueSelect(currentLng, currentLat);
        StudyRoomVenueSelectVO venueSelectVO = MapstructUtils.convert(venueSelectDTO, StudyRoomVenueSelectVO.class);
        return R.ok(venueSelectVO);
    }

    /**
     * 抖音门店列表（比普通门店多 poiId / poiName）
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @GetMapping(value = "/douyin/select")
    public R<StudyRoomDouYinVenueSelectVO> douYinVenueSelect(@RequestParam(value = "currentLng") Double currentLng, @RequestParam(value = "currentLat") Double currentLat) {
        StudyRoomDouYinVenueSelectClientRespDTO venueSelectDTO = voucherClientService.douYinVenueSelect(currentLng, currentLat);
        StudyRoomDouYinVenueSelectVO venueSelectVO = MapstructUtils.convert(venueSelectDTO, StudyRoomDouYinVenueSelectVO.class);
        return R.ok(venueSelectVO);
    }
}
