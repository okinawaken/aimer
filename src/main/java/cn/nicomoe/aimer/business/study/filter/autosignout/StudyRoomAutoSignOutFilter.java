package cn.nicomoe.aimer.business.study.filter.autosignout;

import cn.nicomoe.aimer.business.study.filter.FilterResultDTO;
import cn.nicomoe.aimer.business.study.model.context.StudyRoomAutoSignOutContext;
import org.springframework.core.Ordered;

/**
 * 自动签退执行过滤器
 */
public interface StudyRoomAutoSignOutFilter extends Ordered {

    /**
     * 执行当前过滤环节
     */
    FilterResultDTO<?> doFilter(StudyRoomAutoSignOutContext context);
}
