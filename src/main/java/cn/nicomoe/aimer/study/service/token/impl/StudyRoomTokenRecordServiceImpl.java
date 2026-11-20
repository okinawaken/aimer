package cn.nicomoe.aimer.study.service.token.impl;

import cn.hutool.core.util.StrUtil;
import cn.nicomoe.aimer.model.dto.PageResultDTO;
import cn.nicomoe.aimer.study.constant.StudyRoomCacheConstants;
import cn.nicomoe.aimer.study.model.dto.StudyRoomBindMobileClientRespDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomTokenRecordBatchReqDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomTokenRecordInfoDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomUserDetailClientRespDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomUserPackageItemClientRespDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomUserPackageListClientRespDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomUserSignClientRespDTO;
import cn.nicomoe.aimer.study.model.dto.StudyRoomUserSignListClientRespDTO;
import cn.nicomoe.aimer.study.model.entity.StudyRoomTokenRecordDO;
import cn.nicomoe.aimer.study.model.query.StudyRoomTokenRecordQuery;
import cn.nicomoe.aimer.study.repository.StudyRoomTokenRecordRepository;
import cn.nicomoe.aimer.study.service.client.StudyRoomPackageV3Service;
import cn.nicomoe.aimer.study.service.client.StudyRoomUserV3Service;
import cn.nicomoe.aimer.study.service.token.StudyRoomTokenRecordService;
import cn.nicomoe.aimer.study.service.token.StudyRoomTokenService;
import cn.nicomoe.aimer.study.service.user.StudyRoomUserSettingService;
import cn.nicomoe.aimer.util.CheckUtils;
import cn.nicomoe.aimer.util.GsonUtils;
import cn.nicomoe.aimer.util.MapstructUtils;
import cn.nicomoe.aimer.util.RedisCacheUtils;
import cn.nicomoe.aimer.util.RedisLockUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.task.TaskExecutor;
import org.springframework.stereotype.Service;
import xyz.erupt.core.view.Page;
import xyz.erupt.core.view.SimplePage;
import xyz.erupt.jpa.dao.EruptDao;
import xyz.erupt.jpa.dao.EruptLambdaQuery;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.stream.LongStream;

@Slf4j
@Service
@RequiredArgsConstructor
public class StudyRoomTokenRecordServiceImpl implements StudyRoomTokenRecordService {

    private final EruptDao eruptDao;
    private final StudyRoomTokenRecordRepository tokenRecordRepository;
    private final StudyRoomUserV3Service userV3Service;
    private final StudyRoomPackageV3Service packageV3Service;
    private final StudyRoomTokenService tokenService;
    private final StudyRoomUserSettingService userSettingService;
    private final TaskExecutor taskExecutor;

    @Override
    public PageResultDTO<StudyRoomTokenRecordInfoDTO> page(Page page, StudyRoomTokenRecordQuery query) {
        EruptLambdaQuery<StudyRoomTokenRecordDO> lambdaQuery = eruptDao.lambdaQuery(StudyRoomTokenRecordDO.class)
                .eq(Objects.nonNull(query.getUserId()), StudyRoomTokenRecordDO::getUserId, query.getUserId())
                .likeValue(StrUtil.isNotEmpty(query.getUserName()), StudyRoomTokenRecordDO::getUserName, query.getUserName() + "%")
                .likeValue(StrUtil.isNotEmpty(query.getMobile()), StudyRoomTokenRecordDO::getMobile, query.getMobile() + "%")
                .orderByDesc(StudyRoomTokenRecordDO::getId);
        SimplePage<StudyRoomTokenRecordDO> recordPage = lambdaQuery.page(page.getPageSize(), (page.getPageIndex() - 1) * page.getPageSize());
        List<CompletableFuture<StudyRoomTokenRecordInfoDTO>> completableFutureList = recordPage.getList().stream()
                .map(recordDO -> CompletableFuture.supplyAsync(() -> this.toInfoDTO(recordDO, null), taskExecutor))
                .toList();
        List<StudyRoomTokenRecordInfoDTO> rows = completableFutureList
                .stream()
                .map(CompletableFuture::join)
                .toList();
        return PageResultDTO.build(recordPage.getTotal(), rows);
    }

    @Override
    public StudyRoomTokenRecordInfoDTO get(Long id) {
        StudyRoomTokenRecordDO recordDO = tokenRecordRepository.findById(id).orElse(null);
        CheckUtils.throwIfNull(recordDO, "Token 记录不存在");
        StudyRoomUserSignListClientRespDTO signListDTO = userV3Service.userSignList(0L, recordDO.getToken());
        return this.toInfoDTO(recordDO, signListDTO.getList());
    }

    @Override
    public void batchGenerate(StudyRoomTokenRecordBatchReqDTO req) {
        taskExecutor.execute(() -> {
            String lockKey = StudyRoomCacheConstants.Lock.TOKEN_RECORD_BATCH_GENERATE;
            if (!RedisLockUtils.Locks.tryLockWithWatchdog(lockKey)) {
                log.warn("Token 批量生成任务正在执行中，本次触发已忽略，req={}", GsonUtils.toJson(req));
                return;
            }
            try {
                this.doExecute(req);
            } catch (Exception e) {
                log.error("Token 批量生成任务执行失败，req={}", GsonUtils.toJson(req), e);
            } finally {
                RedisLockUtils.Locks.unlock(lockKey);
            }
        });
    }

    @Override
    public void applyBindMobileToken(Long id, Long userId) {
        StudyRoomTokenRecordDO recordDO = tokenRecordRepository.findById(id).orElse(null);
        CheckUtils.throwIfNull(recordDO, "Token 记录不存在");

        StudyRoomUserDetailClientRespDTO userDetail = userV3Service.userDetail(recordDO.getToken());
        userSettingService.updateToken(recordDO.getToken(), userId);

        StudyRoomBindMobileClientRespDTO respDTO = new StudyRoomBindMobileClientRespDTO();
        respDTO.setToken(recordDO.getToken());
        respDTO.setTrueName(userDetail.getUserName());
        respDTO.setBindMobile(StrUtil.isNotEmpty(userDetail.getMobile()) ? 1 : 0);
        RedisCacheUtils.Strings.set(StudyRoomCacheConstants.Cache.BIND_MOBILE_SELECTED_TOKEN, GsonUtils.toJson(respDTO));
    }

    private void doExecute(StudyRoomTokenRecordBatchReqDTO req) {
        List<CompletableFuture<Void>> futureList = LongStream.rangeClosed(req.getStartUserId(), req.getEndUserId())
                .mapToObj(userId -> CompletableFuture.runAsync(() -> this.generateTokenRecord(userId), taskExecutor))
                .toList();
        CompletableFuture.allOf(futureList.toArray(CompletableFuture[]::new)).join();
    }

    private void generateTokenRecord(Long userId) {
        try {
            String token = tokenService.generate(userId);
            StudyRoomUserDetailClientRespDTO userDetailClientRespDTO = userV3Service.userDetail(token);

            StudyRoomTokenRecordDO existRecordDO = tokenRecordRepository.findByUserId(userId);
            StudyRoomTokenRecordDO recordDO = Objects.nonNull(existRecordDO) ? existRecordDO : new StudyRoomTokenRecordDO();
            recordDO.setUserId(userId);
            recordDO.setUserName(userDetailClientRespDTO.getNickName());
            recordDO.setMobile(userDetailClientRespDTO.getMobile());
            recordDO.setToken(token);
            tokenRecordRepository.save(recordDO);
            log.info("Token 生成任务执行成功，userId={}", userId);
        } catch (Exception e) {
            log.error("Token 生成任务执行失败，userId={}", userId, e);
        }
    }

    private StudyRoomTokenRecordInfoDTO toInfoDTO(StudyRoomTokenRecordDO recordDO, List<StudyRoomUserSignClientRespDTO> signList) {
        StudyRoomTokenRecordInfoDTO recordInfoDTO = MapstructUtils.convert(recordDO, StudyRoomTokenRecordInfoDTO.class);

        StudyRoomUserPackageListClientRespDTO packageListDTO = packageV3Service.userPackageList(recordDO.getToken());
        recordInfoDTO.setPackageList(packageListDTO.getList());
        recordInfoDTO.setSignList(signList);
        return recordInfoDTO;
    }
}
