package cn.nicomoe.aimer.business.study.client;

import cn.nicomoe.aimer.business.study.model.dto.StudyRoomCabinetGridListClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomCabinetGridPriceClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomCabinetLeaseCommitClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomCabinetLeaseCommitClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomCabinetLeaseOrderListClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomCabinetLeaseOverduePayClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomCabinetUserGridListClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomCabinetVenueListClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomCabinetWifiOpenClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomClientResult;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomWxPayParamClientRespDTO;
import com.dtflys.forest.annotation.Get;
import com.dtflys.forest.annotation.JSONBody;
import com.dtflys.forest.annotation.Post;
import com.dtflys.forest.annotation.Query;

/**
 * 储物柜域：门店柜子 → 格口 → 定价 → 下单 → 支付 → 开锁 → 退租。
 */
public interface StudyRoomCabinetClient extends StudyRoomBaseClient {

    /**
     * 储物柜租赁订单。实测该接口不接收业务参数（传空对象即可），因此无请求体
     */
    @Post(url = "/mp/cabinetGrip/v2/lease/order/list")
    StudyRoomClientResult<StudyRoomCabinetLeaseOrderListClientRespDTO> cabinetLeaseOrderList();

    /**
     * 储物柜租赁支付（参数走 query，且 leaseId 必须是整数）
     */
    @Post(url = "/mp/cabinetGrip/v2/lease/pay")
    StudyRoomClientResult<StudyRoomWxPayParamClientRespDTO> cabinetLeasePay(@Query(value = "leaseId") Long leaseId, @Query(value = "userId") Long userId);

    /**
     * 门店的储物柜列表
     */
    @Get(url = "/mp/cabinetGrip/v2/venue/cabinet/list")
    StudyRoomClientResult<StudyRoomCabinetVenueListClientRespDTO> cabinetVenueList(@Query(value = "venueId") Long venueId);

    /**
     * 柜体的格口列表（挑空柜格）
     */
    @Get(url = "/mp/cabinetGrip/v2/cabinet/grid/list")
    StudyRoomClientResult<StudyRoomCabinetGridListClientRespDTO> cabinetGridList(@Query(value = "cabinetId") Integer cabinetId);

    /**
     * 我当前已租的柜格列表
     */
    @Get(url = "/mp/cabinetGrip/v2/user/cabinet/grid/list")
    StudyRoomClientResult<StudyRoomCabinetUserGridListClientRespDTO> cabinetUserGridList(@Query(value = "venueId") Long venueId);

    /**
     * 柜格定价（下单前先查，拿最早可租日期与价格）
     */
    @Get(url = "/mp/cabinetGrip/v2/grid/price")
    StudyRoomClientResult<StudyRoomCabinetGridPriceClientRespDTO> cabinetGridPrice(@Query(value = "gridId") Integer gridId);

    /**
     * 储物柜下单，返回租约ID，随后用它调 {@link #cabinetLeasePay}
     */
    @Post(url = "/mp/cabinetGrip/v2/lease/commit")
    StudyRoomClientResult<StudyRoomCabinetLeaseCommitClientRespDTO> cabinetLeaseCommit(@JSONBody StudyRoomCabinetLeaseCommitClientReqDTO form);

    /**
     * 储物柜开锁（WiFi 开锁，按柜格）
     */
    @Post(url = "/mp/cabinetGrip/v2/wifi/open")
    StudyRoomClientResult<Void> cabinetWifiOpen(@JSONBody StudyRoomCabinetWifiOpenClientReqDTO form);

    /**
     * 储物柜自动退租（按最近一次租约）
     */
    @Get(url = "/mp/cabinetGrip/v2/lease/autoCheckout")
    StudyRoomClientResult<Void> cabinetLeaseAutoCheckout(@Query(value = "lastLeaseId") Long lastLeaseId);

    /**
     * 储物柜逾期支付（参数走 query，返回微信支付参数）
     */
    @Post(url = "/mp/cabinetGrip/v2/lease/overdue/pay")
    StudyRoomClientResult<StudyRoomCabinetLeaseOverduePayClientRespDTO> cabinetLeaseOverduePay(@Query(value = "leaseId") Long leaseId, @Query(value = "userCode") String userCode);

}
