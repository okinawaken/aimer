package cn.nicomoe.aimer.study.service.token;

/**
 * 自习室小程序 Token（JWT）服务。
 */
public interface StudyRoomTokenService {

    /**
     * 生成自习室 Token：从当前时间生效，有效期 360 天。
     */
    String generate(Long userId);
}
