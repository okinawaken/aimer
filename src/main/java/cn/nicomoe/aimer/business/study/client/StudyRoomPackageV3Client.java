package cn.nicomoe.aimer.business.study.client;

import cn.nicomoe.aimer.business.study.constant.StudyRoomApiConstants;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomClientResult;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserOrderListClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserPackageListClientRespDTO;
import com.dtflys.forest.annotation.Get;
import com.dtflys.forest.annotation.Header;

/**
 * 套餐域：我的套餐（显式 token 上下文）
 */
public interface StudyRoomPackageV3Client extends StudyRoomBaseClient {

    /**
     * 我的套餐
     */
    @Get(url = "/mp/user/userPackage/list")
    StudyRoomClientResult<StudyRoomUserPackageListClientRespDTO> userPackageList(@Header(value = StudyRoomApiConstants.Header.HEADER_TOKEN) String token);

    /**
     * 我的订单
     */
    @Get(url = "/mp/user/userOrder/list")
    StudyRoomClientResult<StudyRoomUserOrderListClientRespDTO> userOrderList(@Header(value = StudyRoomApiConstants.Header.HEADER_TOKEN) String token);

}
