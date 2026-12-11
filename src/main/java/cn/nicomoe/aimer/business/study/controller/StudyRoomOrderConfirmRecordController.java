package cn.nicomoe.aimer.business.study.controller;

import cn.nicomoe.aimer.model.dto.PageResultDTO;
import cn.nicomoe.aimer.model.vo.PageResultVO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomOrderConfirmRecordInfoDTO;
import cn.nicomoe.aimer.business.study.model.query.StudyRoomOrderConfirmRecordQuery;
import cn.nicomoe.aimer.business.study.model.vo.StudyRoomOrderConfirmRecordInfoVO;
import cn.nicomoe.aimer.business.study.service.StudyRoomOrderConfirmRecordService;
import cn.nicomoe.aimer.util.MapstructUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import xyz.erupt.core.annotation.EruptRouter;
import xyz.erupt.core.constant.EruptRestPath;
import xyz.erupt.core.view.Page;
import xyz.erupt.core.view.R;

/**
 * 自习室下单确认记录 API：分页查询与详情。
 */
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping(value = EruptRestPath.ERUPT_API + "/business/study/order/confirm-record")
public class StudyRoomOrderConfirmRecordController {

    private final StudyRoomOrderConfirmRecordService orderConfirmRecordService;

    /**
     * 分页查询下单确认记录：按 ID 倒序，{@code pageIndex} 为页码（从 1 开始），支持跳转任意页。
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @GetMapping
    public R<PageResultVO<StudyRoomOrderConfirmRecordInfoVO>> page(Page page, StudyRoomOrderConfirmRecordQuery query) {
        PageResultDTO<StudyRoomOrderConfirmRecordInfoDTO> recordPage = orderConfirmRecordService.page(page, query);
        PageResultVO<StudyRoomOrderConfirmRecordInfoVO> recordVO = recordPage.toVO(StudyRoomOrderConfirmRecordInfoVO.class);
        return R.ok(recordVO);
    }

    /**
     * 查询下单确认记录详情。
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @GetMapping(value = "/{id}")
    public R<StudyRoomOrderConfirmRecordInfoVO> get(@PathVariable(value = "id") Long id) {
        StudyRoomOrderConfirmRecordInfoDTO recordInfoDTO = orderConfirmRecordService.get(id);
        StudyRoomOrderConfirmRecordInfoVO recordInfoVO = MapstructUtils.convert(recordInfoDTO, StudyRoomOrderConfirmRecordInfoVO.class);
        return R.ok(recordInfoVO);
    }
}
