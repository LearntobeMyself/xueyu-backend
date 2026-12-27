package org.example.xueyu.common.result;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 分页响应结构
 * {
 *   "total": 100,
 *   "pages": 10,
 *   "pageNum": 1,
 *   "pageSize": 10,
 *   "list": []
 * }
 */
@Data
@Schema(description = "分页响应结构")
public class PageResult<T> {
    
    @Schema(description = "总记录数", example = "100")
    private Long total;
    
    @Schema(description = "总页数", example = "10")
    private Integer pages;
    
    @Schema(description = "当前页码", example = "1")
    private Integer pageNum;
    
    @Schema(description = "每页数量", example = "10")
    private Integer pageSize;
    
    @Schema(description = "当前页数据列表")
    private List<T> list;

    public PageResult() {
    }

    public PageResult(Long total, Integer pages, Integer pageNum, Integer pageSize, List<T> list) {
        this.total = total;
        this.pages = pages;
        this.pageNum = pageNum;
        this.pageSize = pageSize;
        this.list = list;
    }

    // 快速创建分页结果
    public static <T> PageResult<T> of(Long total, Integer pageNum, Integer pageSize, List<T> list) {
        int pages = (int) Math.ceil((double) total / pageSize);
        return new PageResult<>(total, pages, pageNum, pageSize, list);
    }
}