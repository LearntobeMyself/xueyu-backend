package org.example.xueyu.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("ml_ai_assistant_result")
@Schema(description = "ML AI助理回答结果表")
public class MlAiAssistantResult {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("request_id")
    private String requestId;

    @TableField("person_id")
    private String personId;

    @TableField("question")
    private String question;

    @TableField("answer")
    private String answer;

    @TableField("timestamp")
    private Long timestamp;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
