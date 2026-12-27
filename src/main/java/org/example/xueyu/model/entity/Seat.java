package org.example.xueyu.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 座位信息表
 */
@Data
@TableName("seat")
@Schema(description = "座位实体")
public class Seat {

    @TableId(type = IdType.AUTO)
    @Schema(description = "座位ID", example = "1")
    private Integer id;

    @Schema(description = "座位编码（如：E区-01）", example = "E区-01")
    private String seatCode;

    @Schema(description = "所属自习室ID", example = "1")
    private Integer roomId;

    @Schema(description = "座位类型：SINGLE/DOUBLE/TALKSEATS", example = "SINGLE")
    private String seatType;

    @Schema(description = "座位状态：1=空闲，0=不可用", example = "1")
    private Integer status;

    @Schema(description = "是否带电源：0=否，1=是", example = "0")
    private Integer hasPower;

    @Schema(description = "是否靠窗：0=否，1=是", example = "0")
    private Integer hasWindow;
}