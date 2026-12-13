package cn.nicomoe.aimer.business.study.service.client;

import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserOrderListClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserPackageListClientRespDTO;

/**
 * 套餐域（显式 token 上下文）：基于 v3 客户端，token 由调用方传入，供无登录上下文的线程使用。
 */
public interface StudyRoomPackageV3ClientService {

    /**
     * 我的套餐（指定 token）。
     */
    StudyRoomUserPackageListClientRespDTO userPackageList(String token);

    /**
     * 我的订单（指定 token）。
     */
    StudyRoomUserOrderListClientRespDTO userOrderList(String token);
}
