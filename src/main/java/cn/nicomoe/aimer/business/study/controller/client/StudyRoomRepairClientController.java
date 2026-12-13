package cn.nicomoe.aimer.business.study.controller.client;

import cn.nicomoe.aimer.business.study.model.dto.StudyRoomRepairClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomRepairListClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomRepairSubmitClientReqDTO;
import cn.nicomoe.aimer.business.study.model.vo.StudyRoomRepairListVO;
import cn.nicomoe.aimer.business.study.model.vo.StudyRoomRepairVO;
import cn.nicomoe.aimer.business.study.service.client.StudyRoomRepairClientService;
import cn.nicomoe.aimer.util.MapstructUtils;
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

@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping(value = EruptRestPath.ERUPT_API + "/business/study/repair")
public class StudyRoomRepairClientController {

    private final StudyRoomRepairClientService repairClientService;

    /**
     * 提交报修
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @PostMapping(value = "/submit")
    public R<Void> submitRepair(@RequestBody StudyRoomRepairSubmitClientReqDTO form) {
        repairClientService.submitRepair(form);
        return R.ok();
    }

    /**
     * 报修列表
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @GetMapping(value = "/list")
    public R<StudyRoomRepairListVO> repairList() {
        StudyRoomRepairListClientRespDTO repairListDTO = repairClientService.repairList();
        StudyRoomRepairListVO repairListVO = MapstructUtils.convert(repairListDTO, StudyRoomRepairListVO.class);
        return R.ok(repairListVO);
    }

    /**
     * 报修详情
     */
    @EruptRouter(verifyType = EruptRouter.VerifyType.LOGIN)
    @GetMapping(value = "/detail/{id}")
    public R<StudyRoomRepairVO> repairDetail(@PathVariable(value = "id") Long id) {
        StudyRoomRepairClientRespDTO repairDTO = repairClientService.repairDetail(id);
        StudyRoomRepairVO repairVO = MapstructUtils.convert(repairDTO, StudyRoomRepairVO.class);
        return R.ok(repairVO);
    }
}
