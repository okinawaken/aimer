package cn.nicomoe.aimer.model.vo;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 表格分页数据视图对象
 */
@Data
@NoArgsConstructor
public class PageResultVO<T> implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long total;

    private List<T> rows;

    public PageResultVO(Long total, List<T> list) {
        this.total = total;
        this.rows = list;
    }

    public static <T> PageResultVO<T> build(Long total, List<T> list) {
        PageResultVO<T> pageResultVO = new PageResultVO<>();
        pageResultVO.setTotal(total);
        pageResultVO.setRows(list);
        return pageResultVO;
    }
}
