package cn.nicomoe.aimer.business.study.service;

/**
 * 自动签退执行器
 */
public interface StudyRoomAutoSignOutExecutorService {

    /**
     * 为指定用户执行一次自动签退
     */
    void execute(Long userId);
}
