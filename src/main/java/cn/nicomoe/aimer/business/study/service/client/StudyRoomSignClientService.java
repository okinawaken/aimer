package cn.nicomoe.aimer.business.study.service.client;

import cn.nicomoe.aimer.business.study.model.dto.StudyRoomChangeSeatClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomChangeSeatConfirmClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomChangeSeatConfirmClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomIndexClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomIndexClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomSeatConfirmClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomSeatConfirmClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomSettlePackageClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomSettlePackageClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomSettlementClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomSettlementClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomSignAnotherCheckClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomSignOutClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomSignOutClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomSignSeatListClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomSignSeatMapClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomSignSeatQueryClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserPackageConfirmClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserPackageConfirmClientRespDTO;

import java.util.List;

public interface StudyRoomSignClientService {

    /**
     * 签到首页。
     */
    StudyRoomIndexClientRespDTO studyIndex(StudyRoomIndexClientReqDTO form);

    /**
     * 签到选座座位图。
     */
    StudyRoomSignSeatListClientRespDTO studySeatList(StudyRoomSignSeatQueryClientReqDTO form);

    /**
     * 换座座位图。
     */
    StudyRoomSignSeatMapClientRespDTO studyChangeSeatList(StudyRoomChangeSeatClientReqDTO form);

    /**
     * 签退可选结算套餐。
     */
    List<StudyRoomSettlePackageClientRespDTO> studySettlePackageSelect(StudyRoomSettlePackageClientReqDTO form);

    /**
     * 是否可再签一个座位。
     */
    StudyRoomSignAnotherCheckClientRespDTO studySignAnotherCheck(Long venueId);

    /**
     * 签退。
     */
    StudyRoomSignOutClientRespDTO studySignOut(StudyRoomSignOutClientReqDTO form);

    /**
     * 签到选座确认。
     */
    StudyRoomSeatConfirmClientRespDTO studySeatConfirm(StudyRoomSeatConfirmClientReqDTO form);

    /**
     * 换座确认。
     */
    StudyRoomChangeSeatConfirmClientRespDTO studyChangeSeatConfirm(StudyRoomChangeSeatConfirmClientReqDTO form);

    /**
     * 进入签退结算。
     */
    StudyRoomSettlementClientRespDTO studySettlement(StudyRoomSettlementClientReqDTO form);

    /**
     * 确认签退结算套餐。
     */
    StudyRoomUserPackageConfirmClientRespDTO studyUserPackageConfirm(StudyRoomUserPackageConfirmClientReqDTO form);
}
