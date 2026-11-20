package cn.nicomoe.aimer.aliyu.service.client.impl;

import cn.nicomoe.aimer.aliyu.client.http.v1.AliyuProjectClient;
import cn.nicomoe.aimer.aliyu.model.dto.AliyuClientResult;
import cn.nicomoe.aimer.aliyu.model.dto.HotProjectListRespDTO;
import cn.nicomoe.aimer.aliyu.model.dto.ItemBuyRespDTO;
import cn.nicomoe.aimer.aliyu.model.dto.ItemDetailRespDTO;
import cn.nicomoe.aimer.aliyu.model.dto.ItemQueryReqDTO;
import cn.nicomoe.aimer.aliyu.model.dto.ProjectCityListRespDTO;
import cn.nicomoe.aimer.aliyu.model.dto.ProjectColumnInfoReqDTO;
import cn.nicomoe.aimer.aliyu.model.dto.ProjectColumnInfoRespDTO;
import cn.nicomoe.aimer.aliyu.model.dto.ProjectDetailRespDTO;
import cn.nicomoe.aimer.aliyu.model.dto.ProjectEventRespDTO;
import cn.nicomoe.aimer.aliyu.model.dto.ProjectEventsByDateReqDTO;
import cn.nicomoe.aimer.aliyu.model.dto.ProjectEventsByDateRespDTO;
import cn.nicomoe.aimer.aliyu.model.dto.ProjectHasSaleRemindReqDTO;
import cn.nicomoe.aimer.aliyu.model.dto.ProjectHotReqDTO;
import cn.nicomoe.aimer.aliyu.model.dto.ProjectListReqDTO;
import cn.nicomoe.aimer.aliyu.model.dto.ProjectListRespDTO;
import cn.nicomoe.aimer.aliyu.model.dto.ProjectPrivilegeCheckReqDTO;
import cn.nicomoe.aimer.aliyu.model.dto.ProjectPrivilegeCheckRespDTO;
import cn.nicomoe.aimer.aliyu.model.dto.ProjectShowCalendarReqDTO;
import cn.nicomoe.aimer.aliyu.model.dto.ProjectTypeListRespDTO;
import cn.nicomoe.aimer.aliyu.model.dto.ReceiveBasicInfoRespDTO;
import cn.nicomoe.aimer.aliyu.model.dto.RegionCountryRespDTO;
import cn.nicomoe.aimer.aliyu.model.dto.RegionProvinceRespDTO;
import cn.nicomoe.aimer.aliyu.model.dto.ShowCalendarRespDTO;
import cn.nicomoe.aimer.aliyu.service.client.AliyuProjectService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

/**
 * 阿里鱼项目 / 演出域服务实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AliyuProjectServiceImpl implements AliyuProjectService {

    private final AliyuProjectClient projectClient;

    @Override
    public ProjectListRespDTO projects(ProjectListReqDTO query) {
        try {
            AliyuClientResult<ProjectListRespDTO> result = projectClient.projects(query);
            if (Objects.isNull(result)) {
                return null;
            }
            return result.getData();
        } catch (Exception e) {
            log.warn("调用上游客户端接口失败", e);
            return null;
        }
    }

    @Override
    public ProjectListRespDTO customizableProjects(ProjectListReqDTO query) {
        try {
            AliyuClientResult<ProjectListRespDTO> result = projectClient.customizableProjects(query);
            if (Objects.isNull(result)) {
                return null;
            }
            return result.getData();
        } catch (Exception e) {
            log.warn("调用上游客户端接口失败", e);
            return null;
        }
    }

    @Override
    public ProjectListRespDTO languageProjects(ProjectListReqDTO query) {
        try {
            AliyuClientResult<ProjectListRespDTO> result = projectClient.languageProjects(query);
            if (Objects.isNull(result)) {
                return null;
            }
            return result.getData();
        } catch (Exception e) {
            log.warn("调用上游客户端接口失败", e);
            return null;
        }
    }

    @Override
    public ProjectDetailRespDTO project(String projectToken, Long reqType, String eventDate) {
        try {
            AliyuClientResult<ProjectDetailRespDTO> result = projectClient.project(projectToken, reqType, eventDate);
            if (Objects.isNull(result)) {
                return null;
            }
            return result.getData();
        } catch (Exception e) {
            log.warn("调用上游客户端接口失败", e);
            return null;
        }
    }

    @Override
    public ProjectEventRespDTO event(String eventToken) {
        try {
            AliyuClientResult<ProjectEventRespDTO> result = projectClient.event(eventToken);
            if (Objects.isNull(result)) {
                return null;
            }
            return result.getData();
        } catch (Exception e) {
            log.warn("调用上游客户端接口失败", e);
            return null;
        }
    }

    @Override
    public ProjectEventsByDateRespDTO eventsByDate(ProjectEventsByDateReqDTO query) {
        try {
            AliyuClientResult<ProjectEventsByDateRespDTO> result = projectClient.eventsByDate(query);
            if (Objects.isNull(result)) {
                return null;
            }
            return result.getData();
        } catch (Exception e) {
            log.warn("调用上游客户端接口失败", e);
            return null;
        }
    }

    @Override
    public List<ShowCalendarRespDTO> getShowCalendar(ProjectShowCalendarReqDTO query) {
        try {
            AliyuClientResult<List<ShowCalendarRespDTO>> result = projectClient.getShowCalendar(query);
            if (Objects.isNull(result)) {
                return null;
            }
            return result.getData();
        } catch (Exception e) {
            log.warn("调用上游客户端接口失败", e);
            return null;
        }
    }

    @Override
    public ProjectColumnInfoRespDTO getColumnInfo(ProjectColumnInfoReqDTO query) {
        try {
            AliyuClientResult<ProjectColumnInfoRespDTO> result = projectClient.getColumnInfo(query);
            if (Objects.isNull(result)) {
                return null;
            }
            return result.getData();
        } catch (Exception e) {
            log.warn("调用上游客户端接口失败", e);
            return null;
        }
    }

    @Override
    public HotProjectListRespDTO hotProjectVos(ProjectHotReqDTO query) {
        try {
            AliyuClientResult<HotProjectListRespDTO> result = projectClient.hotProjectVos(query);
            if (Objects.isNull(result)) {
                return null;
            }
            return result.getData();
        } catch (Exception e) {
            log.warn("调用上游客户端接口失败", e);
            return null;
        }
    }

    @Override
    public ProjectPrivilegeCheckRespDTO privilegeCheck(ProjectPrivilegeCheckReqDTO query) {
        try {
            AliyuClientResult<ProjectPrivilegeCheckRespDTO> result = projectClient.privilegeCheck(query);
            if (Objects.isNull(result)) {
                return null;
            }
            return result.getData();
        } catch (Exception e) {
            log.warn("调用上游客户端接口失败", e);
            return null;
        }
    }

    @Override
    public Boolean hasSaleRemind(ProjectHasSaleRemindReqDTO form) {
        try {
            AliyuClientResult<Boolean> result = projectClient.hasSaleRemind(form);
            if (Objects.isNull(result)) {
                return null;
            }
            return result.getData();
        } catch (Exception e) {
            log.warn("调用上游客户端接口失败", e);
            return null;
        }
    }

    @Override
    public List<ProjectTypeListRespDTO> getProjectTypeList() {
        try {
            AliyuClientResult<List<ProjectTypeListRespDTO>> result = projectClient.getProjectTypeList();
            if (Objects.isNull(result)) {
                return null;
            }
            return result.getData();
        } catch (Exception e) {
            log.warn("调用上游客户端接口失败", e);
            return null;
        }
    }

    @Override
    public List<ProjectCityListRespDTO> getProjectCityList() {
        try {
            AliyuClientResult<List<ProjectCityListRespDTO>> result = projectClient.getProjectCityList();
            if (Objects.isNull(result)) {
                return null;
            }
            return result.getData();
        } catch (Exception e) {
            log.warn("调用上游客户端接口失败", e);
            return null;
        }
    }

    @Override
    public List<ProjectCityListRespDTO> getAreaCityList() {
        try {
            AliyuClientResult<List<ProjectCityListRespDTO>> result = projectClient.getAreaCityList();
            if (Objects.isNull(result)) {
                return null;
            }
            return result.getData();
        } catch (Exception e) {
            log.warn("调用上游客户端接口失败", e);
            return null;
        }
    }

    @Override
    public RegionCountryRespDTO getRegionByCountryId(String countryId, String tenantId, String ptnrId) {
        try {
            AliyuClientResult<RegionCountryRespDTO> result = projectClient.getRegionByCountryId(countryId, tenantId, ptnrId);
            if (Objects.isNull(result)) {
                return null;
            }
            return result.getData();
        } catch (Exception e) {
            log.warn("调用上游客户端接口失败", e);
            return null;
        }
    }

    @Override
    public RegionProvinceRespDTO getRegionByProvinceId(String parentId, String countryId) {
        try {
            AliyuClientResult<RegionProvinceRespDTO> result = projectClient.getRegionByProvinceId(parentId, countryId);
            if (Objects.isNull(result)) {
                return null;
            }
            return result.getData();
        } catch (Exception e) {
            log.warn("调用上游客户端接口失败", e);
            return null;
        }
    }

    @Override
    public ReceiveBasicInfoRespDTO loadReceiveBasicInfo() {
        try {
            AliyuClientResult<ReceiveBasicInfoRespDTO> result = projectClient.loadReceiveBasicInfo();
            if (Objects.isNull(result)) {
                return null;
            }
            return result.getData();
        } catch (Exception e) {
            log.warn("调用上游客户端接口失败", e);
            return null;
        }
    }

    @Override
    public ItemDetailRespDTO itemDetail(ItemQueryReqDTO query) {
        try {
            AliyuClientResult<ItemDetailRespDTO> result = projectClient.itemDetail(query);
            if (Objects.isNull(result)) {
                return null;
            }
            return result.getData();
        } catch (Exception e) {
            log.warn("调用上游客户端接口失败", e);
            return null;
        }
    }

    @Override
    public ItemBuyRespDTO itemBuy(ItemQueryReqDTO query) {
        try {
            AliyuClientResult<ItemBuyRespDTO> result = projectClient.itemBuy(query);
            if (Objects.isNull(result)) {
                return null;
            }
            return result.getData();
        } catch (Exception e) {
            log.warn("调用上游客户端接口失败", e);
            return null;
        }
    }
}
