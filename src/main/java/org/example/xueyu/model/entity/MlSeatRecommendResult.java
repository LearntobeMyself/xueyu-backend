package org.example.xueyu.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("ml_seat_recommend_result")
@Schema(description = "ML座位推荐结果表")
public class MlSeatRecommendResult {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("person_id")
    private String personId;

    @TableField("reserve_date")
    private LocalDate reserveDate;

    @TableField("recommendations")
    private String recommendations;

    @TableField("calculate_time")
    private LocalDateTime calculateTime;

    @TableField("calculate_duration")
    private Long calculateDuration;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
