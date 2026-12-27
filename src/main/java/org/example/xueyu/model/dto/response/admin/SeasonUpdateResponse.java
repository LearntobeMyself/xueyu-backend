package org.example.xueyu.model.dto.response.admin;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "赛季更新响应体")
public class SeasonUpdateResponse {

    @Schema(description = "新赛季名称", example = "2024夏季赛季")
    private String newSeasonName;

    @Schema(description = "被清空积分的用户数量", example = "1500")
    private Integer resetCount;
}
