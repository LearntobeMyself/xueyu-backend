package org.example.xueyu.model.dto.request.reserve;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

/**
 * 创建预约请求体
 */
@Data
@Schema(description = "创建预约请求体")
public class ReserveCreateRequest {

    @NotNull(message = "座位ID不能为空")
    @Schema(description = "座位ID", example = "101", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer seatId;

    @NotNull(message = "预约日期不能为空")
    @Schema(description = "预约日期，仅限今日或明日", example = "2024-03-28", requiredMode = Schema.RequiredMode.REQUIRED)
    private LocalDate reserveDate;

    @Pattern(regexp = "^([0-1]?[0-9]|2[0-3]):[0-5][0-9]$", message = "开始时间格式不正确")
    @Schema(description = "开始时间（08:00-22:00）", example = "13:00", requiredMode = Schema.RequiredMode.REQUIRED)
    private String startTime;

    @Pattern(regexp = "^([0-1]?[0-9]|2[0-3]):[0-5][0-9]$", message = "结束时间格式不正确")
    @Schema(description = "结束时间（08:00-22:00，必须大于开始时间）", example = "17:00", requiredMode = Schema.RequiredMode.REQUIRED)
    private String endTime;

    @NotEmpty(message = "预约参与人列表不能为空")
    @Schema(description = "预约参与人列表（personId）", example = "[\"2024091204006\"]", requiredMode = Schema.RequiredMode.REQUIRED)
    private List<String> userList;
}