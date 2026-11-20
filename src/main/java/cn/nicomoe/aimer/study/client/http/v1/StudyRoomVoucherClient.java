package cn.nicomoe.aimer.study.client.http.v1;

import cn.nicomoe.aimer.study.client.http.StudyRoomBaseClient;
import cn.nicomoe.aimer.study.model.dto.StudyRoomClientResult;
import cn.nicomoe.aimer.study.model.dto.StudyRoomConsumeResultClientRespDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomDouYinVerifyClientReqDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomReceiptConsumeClientReqDTO;
import com.dtflys.forest.annotation.JSONBody;
import com.dtflys.forest.annotation.Post;

/**
 * 团购券核销域：美团、抖音。
 */
public interface StudyRoomVoucherClient extends StudyRoomBaseClient {

    /**
     * 美团团购券核销
     */
    @Post(url = "/mp/receipt/consume")
    StudyRoomClientResult<StudyRoomConsumeResultClientRespDTO> receiptConsume(@JSONBody StudyRoomReceiptConsumeClientReqDTO form);

    /**
     * 抖音券核销
     */
    @Post(url = "/mp/douYin/certificate/prepareAndVerify")
    StudyRoomClientResult<StudyRoomConsumeResultClientRespDTO> douYinVerify(@JSONBody StudyRoomDouYinVerifyClientReqDTO form);

}
