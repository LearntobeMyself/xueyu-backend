package org.example.xueyu.model.dto.response.admin;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Schema(description = "管理员预约列表响应体")
public class AdminReserveInfoResponse {

        @Schema(description = "预约记录ID", example = "5001")
        private Long reserveId;

        @Schema(description = "用户ID", example = "2024091204005")
        private String personId;

        @Schema(description = "用户真实姓名", example = "张三")
        private String realName;

        @Schema(description = "座位ID", example = "101")
        private Integer seatId;

        @Schema(description = "自习室名称", example = "静音自习室")
        private String roomName;

        @Schema(description = "预约日期", example = "2024-03-28")
        private LocalDate reserveDate;

        @Schema(description = "开始时间", example = "13:00")
        private String startTime;

        @Schema(description = "结束时间", example = "17:00")
        private String endTime;

        @Schema(description = "预约状态", example = "进行中")
        private String status;

        @Schema(description = "创建时间", example = "2024-03-27 15:20:00")
        private LocalDateTime createTime;

}
