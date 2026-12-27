package org.example.xueyu.model.dto.response.points;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 当前赛季响应体
 */
@Data
@Schema(description = "当前赛季响应体")
public class SeasonCurrentResponse {

    @Schema(description = "赛季名称", example = "2024春季赛季")
    private String seasonName;

    @Schema(description = "我的赛季积分", example = "1250")
    private Integer personalPoints;

    @Schema(description = "我的排名", example = "3")
    private Integer rank;
}
