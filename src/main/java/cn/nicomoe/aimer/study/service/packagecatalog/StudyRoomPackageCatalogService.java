package cn.nicomoe.aimer.study.service.packagecatalog;

import cn.nicomoe.aimer.model.dto.PageResultDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomPackageCatalogBatchReqDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomPackageCatalogInfoDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomPackageCatalogStatsDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomPackageVenueDTO;
import cn.nicomoe.aimer.study.model.query.StudyRoomPackageCatalogQuery;
import xyz.erupt.core.view.Page;

import java.util.List;

/**
 * 自习室套餐库服务：套餐记录落库后的分页查询、详情、门店统计与按套餐 ID 区间批量生成。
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
     * 查询套餐库门店筛选项（实时查询上游门店列表，不落库）。
     */
    List<StudyRoomPackageVenueDTO> listVenues();

    /**
     * 查询套餐库总览统计。参数 shelfStatus：上下架状态过滤，onSale：在售状态过滤（null 表示不限）。
     */
    StudyRoomPackageCatalogStatsDTO stats(Integer shelfStatus, Integer onSale);

    /**
     * 按套餐 ID 区间批量生成套餐记录（一次性任务）：校验区间后异步执行。
     */
    void batchGenerate(StudyRoomPackageCatalogBatchReqDTO req);

    /**
     * 同步每日新增套餐：从库中最大套餐 ID 开始向上逐个探测，遇到第一个不存在的套餐即停止。
     */
    void syncNewPackages();
}
