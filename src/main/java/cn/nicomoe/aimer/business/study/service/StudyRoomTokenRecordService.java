package cn.nicomoe.aimer.business.study.service;

import cn.nicomoe.aimer.model.dto.PageResultDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomTokenRecordBatchReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomTokenRecordBindReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomTokenRecordInfoDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserOrderClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserPackageItemClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserReserveClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserSignClientRespDTO;
import cn.nicomoe.aimer.business.study.model.query.StudyRoomTokenRecordQuery;
import xyz.erupt.core.view.Page;

import java.util.List;

/**
 * 自习室 Token 记录服务：按自习室用户 ID 记录其关联的小程序 Token。
 */
public interface StudyRoomTokenRecordService {

    /**
     * 分页查询 Token 记录：按 ID 倒序，支持指定页码跳转。
     */
    PageResultDTO<StudyRoomTokenRecordInfoDTO> page(Page page, StudyRoomTokenRecordQuery query);

    /**
     * 查询 Token 记录基础信息（不含套餐与签到），不存在时抛出业务异常。
     */
    StudyRoomTokenRecordInfoDTO get(Long id);

    /**
     * 按自习室用户 ID 查询 Token 记录，不存在时返回 {@code null}。
     */
    StudyRoomTokenRecordInfoDTO getByUserId(Long userId);

    /**
     * 按小程序 Token 查询该用户的已购套餐列表。
     */
    List<StudyRoomUserPackageItemClientRespDTO> listPackages(String token);

    /**
     * 按小程序 Token 查询该用户的最近签到列表。
     */
    List<StudyRoomUserSignClientRespDTO> listSigns(String token);

    /**
     * 按小程序 Token 查询该用户的订单列表。
     */
    List<StudyRoomUserOrderClientRespDTO> listOrders(String token);

    /**
     * 按小程序 Token 查询该用户的预约列表。
     */
    List<StudyRoomUserReserveClientRespDTO> listReserves(String token);

    /**
     * 批量生成 Token 记录（一次性任务）：校验用户 ID 区间后异步执行。
     */
    void batchGenerate(StudyRoomTokenRecordBatchReqDTO req);

    /**
     * 同步新增用户 Token 记录（每日任务）：从已同步的最大用户 ID 起顺序探测，为新用户补充记录。
     */
    void syncNewUsers();

    /**
     * 选用指定 Token 作为 bindMobile 接口的返回数据：把 appid 与该 Token 一起保存到用户设置，再写入 Redis 供 {@code bindMobile} 读取。
     */
    void applyBindMobileToken(Long userId, Long id, StudyRoomTokenRecordBindReqDTO req);
}
