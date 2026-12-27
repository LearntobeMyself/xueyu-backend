package org.example.xueyu.model.dto.response.admin;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 后台预约操作响应体（取消/标记爽约）
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "后台预约操作响应体")
public class AdminReservationActionResponse {

    @Schema(description = "预约ID", example = "5001")
    private Long reserveId;

    @Schema(description = "操作后的状态：cancelled/no_show", example = "no_show")
    private String status;
}
