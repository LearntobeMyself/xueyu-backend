package org.example.xueyu.common.result;
import org.example.xueyu.common.result.ResultCode;
import org.example.xueyu.common.result.PageResult;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.util.List;

/**
 * 通用API响应结构
 * {
 *   "code": 200,
 *   "message": "操作成功",
 *   "data": {}
 * }
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "通用API响应结构")
public class ApiResult<T> {
    
    @Schema(description = "业务状态码（非HTTP状态码）", example = "200")
    private Integer code;
    
    @Schema(description = "操作结果描述", example = "操作成功")
    private String message;
    
    @Schema(description = "业务数据（列表/对象/空对象）")
    private T data;

    // 成功响应快捷方法
    public static <T> ApiResult<T> success(String message, T data) {
        return new ApiResult<>(ResultCode.SUCCESS.getCode(), message, data);
    }

    public static <T> ApiResult<T> success(String message) {
        return new ApiResult<>(ResultCode.SUCCESS.getCode(), message, null);
    }

    // 失败响应快捷方法
    public static <T> ApiResult<T> error(Integer code, String message) {
        return new ApiResult<>(code, message, null);
    }


    // 专用于分页查询
    public static <T> ApiResult<PageResult<T>> pageSuccess(Long total, Integer pageNum, Integer pageSize, List<T> list) {
        PageResult<T> pageResult = PageResult.of(total, pageNum, pageSize, list);
        return new ApiResult<>(ResultCode.SUCCESS.getCode(), "查询成功", pageResult);
    }

    public static <T> ApiResult<PageResult<T>> pageSuccess(String message, Long total, Integer pageNum, Integer pageSize, List<T> list) {
        PageResult<T> pageResult = PageResult.of(total, pageNum, pageSize, list);
        return new ApiResult<>(ResultCode.SUCCESS.getCode(), message, pageResult);
    }

    // 判断是否成功
    public boolean isSuccess() {
        return code != null && code == ResultCode.SUCCESS.getCode();
    }

    // 判断是否失败
    public boolean isError() {
        return code != null && code >= ResultCode.BAD_REQUEST.getCode();
    }
}