package cn.nicomoe.aimer.business.study.service;

import cn.nicomoe.aimer.model.dto.PageResultDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyOrderClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyV2PackageConfirmClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomOrderConfirmRecordInfoDTO;
import cn.nicomoe.aimer.business.study.model.query.StudyRoomOrderConfirmRecordQuery;
import xyz.erupt.core.view.Page;

/**
 * 自习室下单确认记录服务：记录用户入口每次下单的请求与结果，仅供审计。
 */
public interface StudyRoomOrderConfirmRecordService {

    /**
     * 分页查询下单确认记录：按 ID 倒序，支持指定页码跳转。
     */
    PageResultDTO<StudyRoomOrderConfirmRecordInfoDTO> page(Page page, StudyRoomOrderConfirmRecordQuery query);

    /**
     * 查询下单确认记录详情，不存在时抛出业务异常。
     */
    StudyRoomOrderConfirmRecordInfoDTO get(Long id);

    /**
     * 记录一次成功的下单，{@code response} 为上游返回的订单信息。
     */
    void recordSuccess(Long userId, StudyRoomBuyV2PackageConfirmClientReqDTO request, StudyRoomBuyOrderClientRespDTO response);

    /**
     * 记录一次失败的下单，{@code errorMessage} 为失败原因。
     */
    void recordFailure(Long userId, StudyRoomBuyV2PackageConfirmClientReqDTO request, String errorMessage);
}
