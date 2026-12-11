package cn.nicomoe.aimer.business.study.filter.autoreserve;

import cn.nicomoe.aimer.business.study.filter.FilterResultDTO;
import cn.nicomoe.aimer.business.study.model.context.StudyRoomAutoReserveContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 自动预约过滤器链，按顺序执行过滤器，遇到失败立即返回。
 */
@Component
@RequiredArgsConstructor
public class StudyRoomAutoReserveFilterChain {

    private final List<StudyRoomAutoReserveFilter> filters;

    /**
     * 按顺序执行过滤器链，遇到失败立即返回
     */
    public FilterResultDTO<?> doFilter(StudyRoomAutoReserveContext context) {
        for (StudyRoomAutoReserveFilter filter : filters) {
            FilterResultDTO<?> result = filter.doFilter(context);
            if (!result.isSuccess()) {
                return result;
            }
        }
        return FilterResultDTO.success();
    }
}
