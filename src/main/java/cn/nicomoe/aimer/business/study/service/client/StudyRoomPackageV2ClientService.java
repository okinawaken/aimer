package cn.nicomoe.aimer.business.study.service.client;

import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyOrderClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyV2PackageConfirmClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyV2PackageDetailClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyV2PackageListClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyV2PackageListClientRespDTO;

/**
 * 套餐域（显式用户上下文）：基于 v2 客户端，用户 ID 由调用方传入，供批量生成/同步等无登录上下文的线程使用。
 */
public interface StudyRoomPackageV2ClientService {

    /**
     * 套餐列表（v2，指定用户）。
     */
    StudyRoomBuyV2PackageListClientRespDTO buyV2PackageList(Long userId, StudyRoomBuyV2PackageListClientReqDTO form);

    /**
     * 套餐详情（v2，指定用户）。
     */
    StudyRoomBuyV2PackageDetailClientRespDTO buyV2PackageDetail(Long userId, Long packageId);

    /**
     * 确认下单（v2，指定用户）。
     */
    StudyRoomBuyOrderClientRespDTO buyV2PackageConfirm(Long userId, StudyRoomBuyV2PackageConfirmClientReqDTO form);
}
