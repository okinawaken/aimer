package cn.nicomoe.aimer.business.study.service.client;

import cn.nicomoe.aimer.business.study.model.dto.StudyRoomConfigClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomNoticeClientRespDTO;

public interface StudyRoomConfigClientService {

    /**
     * 小程序全局配置。
     */
    StudyRoomConfigClientRespDTO sysConfig();

    /**
     * 公告栏。
     */
    StudyRoomNoticeClientRespDTO noticeBoard(Long venueId);
}
