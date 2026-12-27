package org.example.xueyu.model.dto.response.ai;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "待确认的 Agent 写操作")
public class PendingActionResponse {

    private String actionId;
    private String type;
    private String summary;
    private Integer expiresIn;
}
