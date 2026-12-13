package cn.nicomoe.aimer.business.study.service;

import cn.nicomoe.aimer.model.dto.PageResultDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomVenueCatalogBatchReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomVenueCatalogInfoDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomVenueCatalogMapDTO;
import cn.nicomoe.aimer.business.study.model.query.StudyRoomVenueCatalogQuery;
import xyz.erupt.core.view.Page;

import java.util.List;

/**
 * 自习室门店库服务：门店基础信息落库后的分页查询、全量门店查询、按门店 ID 区间批量生成与每日新增同步。
 */
public interface StudyRoomVenueCatalogService {

    /**
     * 分页查询门店记录，分页与排序参数使用 Erupt 的 {@link Page}，结果返回 {@link PageResultDTO}。
     */
    PageResultDTO<StudyRoomVenueCatalogInfoDTO> page(Page page, StudyRoomVenueCatalogQuery query);

    /**
     * 查询全部门店基础信息，供前端一次性标注地图。
     */
    List<StudyRoomVenueCatalogMapDTO> listAll();

    /**
     * 按门店 ID 区间批量生成门店记录（一次性任务）：校验区间后异步执行，上游调用使用 {@code userId} 绑定的凭据。
     */
    void batch(Long userId, StudyRoomVenueCatalogBatchReqDTO req);

    /**
     * 同步每日新增门店：从库中最大门店 ID 开始向上逐个探测，遇到第一个不存在的门店即停止，上游调用使用 {@code userId} 绑定的凭据。
     */
    void sync(Long userId);
}
