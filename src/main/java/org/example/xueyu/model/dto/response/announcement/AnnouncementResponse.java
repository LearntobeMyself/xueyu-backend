package org.example.xueyu.model.dto.response.announcement;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.example.xueyu.model.entity.Announcement;

import java.util.List;

/**
 * 系统公告列表响应体
 */
@Data
@Schema(description = "系统公告列表响应体")
public class AnnouncementResponse {

    @Schema(description = "公告列表")
    private List<Announcement> list;
}