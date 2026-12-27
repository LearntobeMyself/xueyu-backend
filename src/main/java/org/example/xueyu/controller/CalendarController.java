package org.example.xueyu.controller;

import org.example.xueyu.common.result.ApiResult;
import org.example.xueyu.common.constant.MessageConstant;
import org.example.xueyu.model.dto.response.calendar.*;
import org.example.xueyu.service.CalendarService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "日历相关接口", description = "打卡日历功能")
public class CalendarController {

    @Autowired
    private CalendarService calendarService;

    /**
     * 9.1 查询打卡日历
     */
    @GetMapping("/calendar")
    @Operation(summary = "查询打卡日历", description = "普通用户权限，需要携带Token")
    public ApiResult<CalendarResponse> getCalendar() {
        CalendarResponse response = calendarService.getCalendar();
        return ApiResult.success(MessageConstant.OPERATION_SUCCESS, response);
    }
}
