package org.example.xueyu.model.dto.response.social;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 添加学习搭子响应体
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "添加学习搭子响应体")
public class BuddyAddResponse {

    @Schema(description = "新搭子关系ID", example = "3")
    private Long buddyId;
}
