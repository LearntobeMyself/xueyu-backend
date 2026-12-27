package org.example.xueyu.service;

import org.example.xueyu.model.dto.request.study.StudyRecordRequest;
import org.example.xueyu.model.dto.response.study.StudyAnalysisResponse;
import org.example.xueyu.model.dto.response.study.StudyRecordResponse;

import java.time.LocalDate;
import java.util.List;

public interface StudyService {

    /**
     * 上报学习记录（按日合并），并同步用户累计学习数据
     */
    void reportStudyRecord(StudyRecordRequest request);

    /**
     * 查询当前用户的学习记录列表（可选日期范围，默认最近30天）
     */
    List<StudyRecordResponse> getStudyRecords(LocalDate startDate, LocalDate endDate);

    /**
     * 学习分析（累计/日均/连续天数/按日明细）
     */
    StudyAnalysisResponse getStudyAnalysis();
}
