package org.example.xueyu.model.dto.response.admin;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Schema(description = "公告创建响应体")
public class AnnouncementCreateResponse {

    @Schema(description = "公告ID", example = "2002")
    private Long announcementId;

    @Schema(description = "创建时间", example = "2024-03-28 10:30:00")
    private LocalDateTime createTime;
}
