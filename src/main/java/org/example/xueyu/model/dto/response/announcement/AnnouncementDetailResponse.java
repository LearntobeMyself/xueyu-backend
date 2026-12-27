package org.example.xueyu.model.dto.response.announcement;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.example.xueyu.model.entity.Announcement;

/**
 * 系统公告详情响应体
 * 直接使用Announcement实体类
 */
@Data
@Schema(description = "系统公告详情响应体")
public class AnnouncementDetailResponse {

    @Schema(description = "公告详情")
    private Announcement data;
}