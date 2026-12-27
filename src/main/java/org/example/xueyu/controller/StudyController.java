package org.example.xueyu.controller;

import org.example.xueyu.common.result.ApiResult;
import org.example.xueyu.common.constant.MessageConstant;
import org.example.xueyu.model.dto.request.study.StudyRecordRequest;
import org.example.xueyu.model.dto.response.study.StudyAnalysisResponse;
import org.example.xueyu.model.dto.response.study.StudyPortraitResponse;
import org.example.xueyu.model.dto.response.study.StudyRecordResponse;
import org.example.xueyu.service.StudyPortraitService;
import org.example.xueyu.service.StudyService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/study")
@Tag(name = "学习记录相关接口", description = "学习记录上报、查询与学习分析")
public class StudyController {

    @Autowired
    private StudyService studyService;

    @Autowired
    private StudyPortraitService studyPortraitService;

    /**
     * 9.1 上报学习记录
     */
    @PostMapping("/record")
    @Operation(summary = "上报学习记录", description = "普通用户权限，需要携带Token。按日合并累计，重复上报会累加")
    public ApiResult<String> reportStudyRecord(@Valid @RequestBody StudyRecordRequest request) {
        studyService.reportStudyRecord(request);
        return ApiResult.success(MessageConstant.OPERATION_SUCCESS);
    }

    /**
     * 9.2 查询学习记录列表
     */
    @GetMapping("/records")
    @Operation(summary = "查询学习记录列表", description = "普通用户权限，需要携带Token。默认返回最近30天")
    public ApiResult<List<StudyRecordResponse>> getStudyRecords(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        List<StudyRecordResponse> response = studyService.getStudyRecords(startDate, endDate);
        return ApiResult.success(MessageConstant.OPERATION_SUCCESS, response);
    }

    /**
     * 9.3 学习分析
     */
    @GetMapping("/analysis")
    @Operation(summary = "学习分析", description = "普通用户权限，需要携带Token。返回累计/日均/连续天数与按日明细")
    public ApiResult<StudyAnalysisResponse> getStudyAnalysis() {
        StudyAnalysisResponse response = studyService.getStudyAnalysis();
        return ApiResult.success(MessageConstant.OPERATION_SUCCESS, response);
    }

    /**
     * 学习画像。只读聚合，不改已有学习记录接口。
     */
    @GetMapping("/portrait")
    @Operation(summary = "学习画像", description = "普通用户权限，需要携带Token。聚合近14天行为，不修改学习记录、预约或番茄钟")
    public ApiResult<StudyPortraitResponse> getStudyPortrait() {
        return ApiResult.success(MessageConstant.OPERATION_SUCCESS, studyPortraitService.getPortrait());
    }
}
