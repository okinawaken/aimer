package cn.nicomoe.aimer.business.study.service;

import cn.nicomoe.aimer.model.dto.PageResultDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomPackageCatalogBatchReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomPackageCatalogInfoDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomPackageCatalogStatsDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomPackageCatalogVenueDTO;
import cn.nicomoe.aimer.business.study.model.query.StudyRoomPackageCatalogQuery;
import xyz.erupt.core.view.Page;

import java.util.List;

/**
 * 自习室套餐库服务：套餐记录落库后的分页查询、详情、门店与座位区域筛选项、统计与按套餐 ID 区间批量生成。
 */
public interface StudyRoomPackageCatalogService {

    /**
     * 分页查询套餐记录，分页与排序参数使用 Erupt 的 {@link Page}，结果返回 {@link PageResultDTO}。
     */
    PageResultDTO<StudyRoomPackageCatalogInfoDTO> page(Page page, StudyRoomPackageCatalogQuery query);

    /**
     * 按套餐 ID 查询记录详情，不存在时抛出业务异常。
     */
    StudyRoomPackageCatalogInfoDTO get(Long packageId);

    /**
     * 查询套餐库门店与座位区域筛选项。
     */
    List<StudyRoomPackageCatalogVenueDTO> listVenueOptions();

    /**
     * 查询套餐库可用时长筛选项（去重后的可用时长说明），筛选条件与分页查询保持一致。
     */
    List<String> listDurationOptions(StudyRoomPackageCatalogQuery query);

    /**
     * 查询套餐库总览统计：套餐总数与套餐类型筛选项（不含各类型数量）。
     */
    StudyRoomPackageCatalogStatsDTO stats();

    /**
     * 按套餐 ID 区间批量生成套餐记录（一次性任务）：校验区间后异步执行，上游调用使用 {@code userId} 绑定的凭据。
     */
    void batchGenerate(Long userId, StudyRoomPackageCatalogBatchReqDTO req);

    /**
     * 同步每日新增套餐：从库中最大套餐 ID 开始向上逐个探测，遇到第一个不存在的套餐即停止，上游调用使用 {@code userId} 绑定的凭据。
     */
    void syncNewPackages(Long userId);
}
