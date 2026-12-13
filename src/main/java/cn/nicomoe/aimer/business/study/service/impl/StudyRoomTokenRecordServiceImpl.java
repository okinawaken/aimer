package cn.nicomoe.aimer.business.study.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.collection.ListUtil;
import cn.hutool.core.convert.Convert;
import cn.hutool.core.util.StrUtil;
import cn.nicomoe.aimer.business.study.constant.StudyRoomCacheConstants;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomBindMobileClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomTokenRecordBatchReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomTokenRecordBindReqDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomTokenRecordInfoDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserDetailClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserOrderClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserOrderListClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserPackageItemClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserPackageListClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserReserveClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserReserveListClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserSignClientRespDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserSignListClientRespDTO;
import cn.nicomoe.aimer.business.study.model.entity.StudyRoomTokenRecordDO;
import cn.nicomoe.aimer.business.study.model.query.StudyRoomTokenRecordQuery;
import cn.nicomoe.aimer.business.study.repository.StudyRoomTokenRecordRepository;
import cn.nicomoe.aimer.business.study.service.StudyRoomTokenGenerateService;
import cn.nicomoe.aimer.business.study.service.StudyRoomTokenRecordService;
import cn.nicomoe.aimer.business.study.service.StudyRoomUserSettingService;
import cn.nicomoe.aimer.business.study.service.client.StudyRoomPackageV3ClientService;
import cn.nicomoe.aimer.business.study.service.client.StudyRoomReserveV3ClientService;
import cn.nicomoe.aimer.business.study.service.client.StudyRoomUserV3ClientService;
import cn.nicomoe.aimer.model.dto.PageResultDTO;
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
    private final StudyRoomUserV3ClientService userV3ClientService;
    private final StudyRoomPackageV3ClientService packageV3ClientService;
    private final StudyRoomReserveV3ClientService reserveV3ClientService;
    private final StudyRoomTokenGenerateService tokenService;
    private final StudyRoomUserSettingService userSettingService;
    private final TaskExecutor taskExecutor;

    @Override
    public PageResultDTO<StudyRoomTokenRecordInfoDTO> page(Page page, StudyRoomTokenRecordQuery query) {
        EruptLambdaQuery<StudyRoomTokenRecordDO> lambdaQuery = eruptDao.lambdaQuery(StudyRoomTokenRecordDO.class)
                .eq(Objects.nonNull(query.getUserId()), StudyRoomTokenRecordDO::getUserId, query.getUserId())
                .like(StrUtil.isNotEmpty(query.getUserName()), StudyRoomTokenRecordDO::getUserName, query.getUserName())
                .like(StrUtil.isNotEmpty(query.getNickname()), StudyRoomTokenRecordDO::getNickname, query.getNickname())
                .likeValue(StrUtil.isNotEmpty(query.getMobile()), StudyRoomTokenRecordDO::getMobile, StrUtil.addSuffixIfNot(query.getMobile(), "%"))
                .orderByDesc(StudyRoomTokenRecordDO::getUserId);
        SimplePage<StudyRoomTokenRecordDO> recordPage = lambdaQuery.page(page.getPageSize(), (page.getPageIndex() - 1) * page.getPageSize());
        List<StudyRoomTokenRecordInfoDTO> rows = recordPage.getList().stream()
                .map(recordDO -> MapstructUtils.convert(recordDO, StudyRoomTokenRecordInfoDTO.class))
                .toList();
        return PageResultDTO.build(recordPage.getTotal(), rows);
    }

    @Override
    public StudyRoomTokenRecordInfoDTO get(Long id) {
        StudyRoomTokenRecordDO recordDO = tokenRecordRepository.findById(id).orElse(null);
        CheckUtils.throwIfNull(recordDO, "Token 记录不存在");
        return MapstructUtils.convert(recordDO, StudyRoomTokenRecordInfoDTO.class);
    }

    @Override
    public StudyRoomTokenRecordInfoDTO getByUserId(Long userId) {
        StudyRoomTokenRecordDO recordDO = tokenRecordRepository.findByUserId(userId);
        CheckUtils.throwIfNull(recordDO, "Token 记录不存在");
        return MapstructUtils.convert(recordDO, StudyRoomTokenRecordInfoDTO.class);
    }

    @Override
    public List<StudyRoomUserPackageItemClientRespDTO> listPackages(String token) {
        StudyRoomUserPackageListClientRespDTO packageListDTO = packageV3ClientService.userPackageList(token);
        return packageListDTO.getList();
    }

    @Override
    public List<StudyRoomUserSignClientRespDTO> listSigns(String token) {
        StudyRoomUserSignListClientRespDTO signListDTO = userV3ClientService.userSignList(0L, token);
        return signListDTO.getList();
    }

    @Override
    public List<StudyRoomUserOrderClientRespDTO> listOrders(String token) {
        StudyRoomUserOrderListClientRespDTO orderListDTO = packageV3ClientService.userOrderList(token);
        return CollUtil.emptyIfNull(orderListDTO.getList());
    }

    @Override
    public List<StudyRoomUserReserveClientRespDTO> listReserves(String token) {
        StudyRoomUserReserveListClientRespDTO reserveListDTO = reserveV3ClientService.userReserveList(token);
        return CollUtil.emptyIfNull(reserveListDTO.getList());
    }

    @Override
    public void batchGenerate(StudyRoomTokenRecordBatchReqDTO req) {
        taskExecutor.execute(() -> {
            String lockKey = StudyRoomCacheConstants.Lock.TOKEN_RECORD_BATCH_GENERATE;
            if (!RedisLockUtils.Locks.tryLockWithWatchdog(lockKey)) {
                log.error("Token 批量生成任务正在执行中，本次触发已忽略，req={}", GsonUtils.toJson(req));
                return;
            }
            try {
                List<Long> userIdList = LongStream.rangeClosed(req.getStartUserId(), req.getEndUserId())
                        .boxed()
                        .toList();
                CompletableFuture<?>[] futureList = ListUtil.split(userIdList, 1000).stream()
                        .map(subUserIdList -> CompletableFuture.runAsync(() -> subUserIdList.forEach(this::doExecute), taskExecutor))
                        .toArray(CompletableFuture[]::new);
                CompletableFuture.allOf(futureList).join();
            } catch (Exception e) {
                log.error("Token 批量生成任务执行失败，req={}", GsonUtils.toJson(req), e);
            } finally {
                RedisLockUtils.Locks.unlock(lockKey);
            }
        });
    }

    @Override
    public void syncNewUsers() {
        taskExecutor.execute(() -> {
            String lockKey = StudyRoomCacheConstants.Lock.TOKEN_RECORD_BATCH_GENERATE;
            if (!RedisLockUtils.Locks.tryLockWithWatchdog(lockKey)) {
                log.error("Token 每日同步任务正在执行中，本次触发已忽略");
                return;
            }
            try {
                Long maxUserId = Convert.toLong(eruptDao.lambdaQuery(StudyRoomTokenRecordDO.class).max(StudyRoomTokenRecordDO::getUserId));
                long currentUserId = Objects.isNull(maxUserId) ? 1L : maxUserId + 1;
                while (true) {
                    this.doExecute(currentUserId);
                    StudyRoomTokenRecordDO existTokenRecordDO = tokenRecordRepository.findByUserId(currentUserId);
                    if (Objects.isNull(existTokenRecordDO)) {
                        break;
                    }
                    currentUserId++;
                }
            } catch (Exception e) {
                log.error("Token 每日同步任务执行失败", e);
            } finally {
                RedisLockUtils.Locks.unlock(lockKey);
            }
        });
    }

    @Override
    public void applyBindMobileToken(Long userId, Long id, StudyRoomTokenRecordBindReqDTO req) {
        StudyRoomTokenRecordDO recordDO = tokenRecordRepository.findById(id).orElse(null);
        CheckUtils.throwIfNull(recordDO, "Token 记录不存在");
        StudyRoomUserDetailClientRespDTO userDetail = userV3ClientService.userDetail(recordDO.getToken());

        userSettingService.updateTokenAndAppid(userId, recordDO.getToken(), req.getAppid());

        StudyRoomBindMobileClientRespDTO respDTO = new StudyRoomBindMobileClientRespDTO();
        respDTO.setToken(recordDO.getToken());
        respDTO.setTrueName(userDetail.getUserName());
        respDTO.setMobile(userDetail.getMobile());
        RedisCacheUtils.Strings.set(StudyRoomCacheConstants.Cache.BIND_MOBILE_SELECTED_TOKEN, GsonUtils.toJson(respDTO));
    }

    private void doExecute(Long userId) {
        try {
            String token = tokenService.generate(userId);
            StudyRoomUserDetailClientRespDTO userDetailClientRespDTO = userV3ClientService.userDetail(token);

            StudyRoomTokenRecordDO existRecordDO = tokenRecordRepository.findByUserId(userId);
            StudyRoomTokenRecordDO recordDO = Objects.nonNull(existRecordDO) ? existRecordDO : new StudyRoomTokenRecordDO();
            recordDO.setUserId(userId);
            recordDO.setUserName(userDetailClientRespDTO.getUserName());
            recordDO.setNickname(userDetailClientRespDTO.getNickName());
            recordDO.setMobile(userDetailClientRespDTO.getMobile());
            recordDO.setToken(token);
            tokenRecordRepository.save(recordDO);
            log.info("Token 生成任务执行成功，userId={}", userId);
        } catch (Exception e) {
            log.error("Token 生成任务执行失败，userId={}", userId, e);
        }
    }
}
