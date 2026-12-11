package cn.nicomoe.aimer.model.dto;

import cn.nicomoe.aimer.model.vo.PageResultVO;
import cn.nicomoe.aimer.util.MapstructUtils;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 表格分页数据对象
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PageResultDTO<T> implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long total;

    private List<T> rows;

    public static <T> PageResultDTO<T> build() {
        return build(0L, List.of());
    }

    public static <T> PageResultDTO<T> build(Long total, List<T> list) {
        PageResultDTO<T> pageResultDTO = new PageResultDTO<>();
        pageResultDTO.setTotal(total);
        pageResultDTO.setRows(list);
        return pageResultDTO;
    }

    public <V> PageResultVO<V> toVO(Class<V> voClass) {
        return PageResultVO.build(this.total, MapstructUtils.convert(this.rows, voClass));
    }
}
