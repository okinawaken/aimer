package cn.nicomoe.aimer.business.study.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.nicomoe.aimer.business.study.enums.StudyRoomOrderConfirmStatusEnum;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyOrderClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBuyV2PackageConfirmClientReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomOrderConfirmRecordInfoDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserDetailClientRespDTO;
import cn.nicomoe.aimer.business.study.model.entity.StudyRoomOrderConfirmRecordDO;
import cn.nicomoe.aimer.business.study.model.query.StudyRoomOrderConfirmRecordQuery;
import cn.nicomoe.aimer.business.study.repository.StudyRoomOrderConfirmRecordRepository;
import cn.nicomoe.aimer.business.study.service.StudyRoomOrderConfirmRecordService;
import cn.nicomoe.aimer.business.study.service.client.StudyRoomUserClientService;
import cn.nicomoe.aimer.model.dto.PageResultDTO;
import cn.nicomoe.aimer.util.CheckUtils;
import cn.nicomoe.aimer.util.GsonUtils;
import cn.nicomoe.aimer.util.MapstructUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import xyz.erupt.core.view.Page;
import xyz.erupt.core.view.SimplePage;
import xyz.erupt.jpa.dao.EruptDao;
import xyz.erupt.jpa.dao.EruptLambdaQuery;

import java.util.List;
import java.util.Objects;

/**
 * 自习室下单确认记录服务实现
 */
@Service
@RequiredArgsConstructor
public class StudyRoomOrderConfirmRecordServiceImpl implements StudyRoomOrderConfirmRecordService {

    private final EruptDao eruptDao;
    private final StudyRoomUserClientService userClientService;
    private final StudyRoomOrderConfirmRecordRepository orderConfirmRecordRepository;

    @Override
    public PageResultDTO<StudyRoomOrderConfirmRecordInfoDTO> page(Page page, StudyRoomOrderConfirmRecordQuery query) {
        EruptLambdaQuery<StudyRoomOrderConfirmRecordDO> lambdaQuery = eruptDao.lambdaQuery(StudyRoomOrderConfirmRecordDO.class)
                .eq(Objects.nonNull(query.getUserId()), StudyRoomOrderConfirmRecordDO::getUserId, query.getUserId())
                .like(StrUtil.isNotEmpty(query.getUserName()), StudyRoomOrderConfirmRecordDO::getUserName, query.getUserName())
                .like(StrUtil.isNotEmpty(query.getNickname()), StudyRoomOrderConfirmRecordDO::getNickname, query.getNickname())
                .likeValue(StrUtil.isNotEmpty(query.getMobile()), StudyRoomOrderConfirmRecordDO::getMobile, StrUtil.addSuffixIfNot(query.getMobile(), "%"))
                .eq(Objects.nonNull(query.getPackageId()), StudyRoomOrderConfirmRecordDO::getPackageId, query.getPackageId())
                .in(CollUtil.isNotEmpty(query.getPackageType()), StudyRoomOrderConfirmRecordDO::getPackageType, query.getPackageType())
                .like(StrUtil.isNotEmpty(query.getPackageName()), StudyRoomOrderConfirmRecordDO::getPackageName, query.getPackageName())
                .eq(Objects.nonNull(query.getStatus()), StudyRoomOrderConfirmRecordDO::getStatus, query.getStatus())
                .orderByDesc(StudyRoomOrderConfirmRecordDO::getId);
        SimplePage<StudyRoomOrderConfirmRecordDO> recordPage = lambdaQuery.page(page.getPageSize(), (page.getPageIndex() - 1) * page.getPageSize());
        List<StudyRoomOrderConfirmRecordInfoDTO> rows = recordPage.getList().stream()
                .map(recordDO -> MapstructUtils.convert(recordDO, StudyRoomOrderConfirmRecordInfoDTO.class))
                .toList();
        return PageResultDTO.build(recordPage.getTotal(), rows);
    }

    @Override
    public StudyRoomOrderConfirmRecordInfoDTO get(Long id) {
        StudyRoomOrderConfirmRecordDO recordDO = orderConfirmRecordRepository.findById(id).orElse(null);
        CheckUtils.throwIfNull(recordDO, "下单确认记录不存在");
        return MapstructUtils.convert(recordDO, StudyRoomOrderConfirmRecordInfoDTO.class);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void recordSuccess(Long userId, StudyRoomBuyV2PackageConfirmClientReqDTO request, StudyRoomBuyOrderClientRespDTO response) {
        this.record(userId, request, response, StudyRoomOrderConfirmStatusEnum.SUCCESS.getValue(), null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void recordFailure(Long userId, StudyRoomBuyV2PackageConfirmClientReqDTO request, String errorMessage) {
        this.record(userId, request, null, StudyRoomOrderConfirmStatusEnum.FAILED.getValue(), errorMessage);
    }

    private void record(Long userId, StudyRoomBuyV2PackageConfirmClientReqDTO request, Object response, Integer status, String errorMessage) {
        StudyRoomUserDetailClientRespDTO userDetailClientRespDTO = userClientService.userDetail();

        StudyRoomOrderConfirmRecordDO recordDO = new StudyRoomOrderConfirmRecordDO();
        recordDO.setUserId(userId);
        recordDO.setUserName(userDetailClientRespDTO.getUserName());
        recordDO.setNickname(userDetailClientRespDTO.getNickName());
        recordDO.setMobile(userDetailClientRespDTO.getMobile());
        recordDO.setPackageId(request.getPackageId());
        recordDO.setPackageType(request.getPackageType());
        recordDO.setPackageName(request.getPackageName());
        recordDO.setPurchaseNum(request.getPurchaseNum());
        recordDO.setStatus(status);
        recordDO.setRequestJson(GsonUtils.toJson(request));
        recordDO.setResponseJson(GsonUtils.toJson(response));
        recordDO.setErrorMessage(errorMessage);
        orderConfirmRecordRepository.save(recordDO);
    }
}
