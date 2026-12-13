package cn.nicomoe.aimer.business.study.client;

import cn.nicomoe.aimer.business.study.constant.StudyRoomApiConstants;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyOrderClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyV2PackageConfirmClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyV2PackageDetailClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyV2PackageListClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyV2PackageListClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomClientResult;
import com.dtflys.forest.annotation.Get;
import com.dtflys.forest.annotation.JSONBody;
import com.dtflys.forest.annotation.Post;
import com.dtflys.forest.annotation.Var;

/**
 * 套餐域（显式用户上下文）：套餐列表、详情与下单，供批量生成/同步等无登录上下文的线程使用。
 */
public interface StudyRoomPackageV2Client extends StudyRoomBaseClient {

    /**
     * 套餐列表（v2，按门店/区域/类型筛选）
     */
    @Post(url = "/mp/buy/v2/package/list")
    StudyRoomClientResult<StudyRoomBuyV2PackageListClientRespDTO> buyV2PackageList(@JSONBody StudyRoomBuyV2PackageListClientReqDTO form, @Var(value = StudyRoomApiConstants.Variable.SYS_USER_ID) Long userId);

    /**
     * 套餐详情（v2）
     */
    @Get(url = "/mp/buy/v2/package/detail/${packageId}")
    StudyRoomClientResult<StudyRoomBuyV2PackageDetailClientRespDTO> buyV2PackageDetail(@Var(value = "packageId") Long packageId, @Var(value = StudyRoomApiConstants.Variable.SYS_USER_ID) Long userId);

    /**
     * 确认下单（v2）
     */
    @Post(url = "/mp/buy/v2/package/confirm")
    StudyRoomClientResult<StudyRoomBuyOrderClientRespDTO> buyV2PackageConfirm(@JSONBody StudyRoomBuyV2PackageConfirmClientReqDTO form, @Var(value = StudyRoomApiConstants.Variable.SYS_USER_ID) Long userId);

}
