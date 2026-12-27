package org.example.xueyu.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("ml_todo_suggestion_result")
@Schema(description = "ML待办建议结果表")
public class MlTodoSuggestionResult {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("person_id")
    private String personId;

    @TableField("suggestion")
    private String suggestion;

    @TableField("timestamp")
    private Long timestamp;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
