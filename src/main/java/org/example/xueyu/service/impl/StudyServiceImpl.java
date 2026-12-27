package org.example.xueyu.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.example.xueyu.common.exception.BusinessException;
import org.example.xueyu.common.result.ResultCode;
import org.example.xueyu.mapper.StudyRecordMapper;
import org.example.xueyu.mapper.UserMapper;
import org.example.xueyu.model.dto.request.study.StudyRecordRequest;
import org.example.xueyu.model.dto.response.study.StudyAnalysisResponse;
import org.example.xueyu.model.dto.response.study.StudyRecordResponse;
import org.example.xueyu.model.entity.StudyRecord;
import org.example.xueyu.model.entity.User;
import org.example.xueyu.service.StudyService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
public class StudyServiceImpl implements StudyService {

    /** 分析/列表默认回溯天数 */
    private static final int DEFAULT_RANGE_DAYS = 30;

    @Autowired
    private StudyRecordMapper studyRecordMapper;

    @Autowired
    private UserMapper userMapper;

    private String getCurrentPersonId() {
        Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (principal instanceof String personId && !personId.isBlank()) {
            return personId;
        }
        throw new BusinessException(ResultCode.UNAUTHORIZED.getCode(), "未授权：用户未登录");
    }

    @Override
    @Transactional
    public void reportStudyRecord(StudyRecordRequest request) {
        String personId = getCurrentPersonId();
        User user = userMapper.selectByPersonId(personId);
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND.getCode(), "用户不存在");
        }

        int duration = request.getDuration();
        int pomodoros = request.getCompletedPomodoros() == null ? 0 : request.getCompletedPomodoros();
        LocalDate today = LocalDate.now();

        // 1. 按「用户+日期」合并学习记录，重复上报累加而不是新增
        StudyRecord record = studyRecordMapper.selectOne(
                new LambdaQueryWrapper<StudyRecord>()
                        .eq(StudyRecord::getPersonId, personId)
                        .eq(StudyRecord::getStudyDate, today)
        );

        boolean firstRecordOfDay = (record == null);
        if (firstRecordOfDay) {
            record = new StudyRecord();
            record.setPersonId(personId);
            record.setStudyDate(today);
            record.setDuration(duration);
            record.setCompletedPomodoros(pomodoros);
            studyRecordMapper.insert(record);
        } else {
            record.setDuration(record.getDuration() + duration);
            record.setCompletedPomodoros(
                    (record.getCompletedPomodoros() == null ? 0 : record.getCompletedPomodoros()) + pomodoros);
            studyRecordMapper.updateById(record);
        }

        // 2. 同步用户累计数据：总时长（小时）、总番茄钟、总学习天数、连续天数
        user.setTotalStudyTime(BigDecimal.valueOf(
                (user.getTotalStudyTime() == null ? BigDecimal.ZERO : user.getTotalStudyTime())
                        .doubleValue() + duration / 60.0).setScale(1, RoundingMode.HALF_UP));
        user.setTotalPomodoro((user.getTotalPomodoro() == null ? 0 : user.getTotalPomodoro()) + pomodoros);
        if (firstRecordOfDay) {
            user.setTotalStudyDay((user.getTotalStudyDay() == null ? 0 : user.getTotalStudyDay()) + 1);
            user.setConsecutiveDays(computeConsecutiveDays(personId, today));
        }
        userMapper.updateById(user);
    }

    /**
     * 计算截至 referenceDate 的连续学习天数（当天已写入记录）
     */
    private int computeConsecutiveDays(String personId, LocalDate referenceDate) {
        List<StudyRecord> records = studyRecordMapper.selectList(
                new LambdaQueryWrapper<StudyRecord>()
                        .eq(StudyRecord::getPersonId, personId)
                        .le(StudyRecord::getStudyDate, referenceDate)
                        .orderByDesc(StudyRecord::getStudyDate)
        );
        int streak = 0;
        LocalDate expected = referenceDate;
        for (StudyRecord r : records) {
            if (r.getStudyDate().equals(expected)) {
                streak++;
                expected = expected.minusDays(1);
            } else if (r.getStudyDate().isBefore(expected)) {
                break;
            }
        }
        return streak;
    }

    @Override
    public List<StudyRecordResponse> getStudyRecords(LocalDate startDate, LocalDate endDate) {
        String personId = getCurrentPersonId();
        User user = userMapper.selectByPersonId(personId);
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND.getCode(), "用户不存在");
        }

        LocalDate end = endDate == null ? LocalDate.now() : endDate;
        LocalDate start = startDate == null ? end.minusDays(DEFAULT_RANGE_DAYS - 1L) : startDate;

        List<StudyRecord> records = studyRecordMapper.selectList(
                new LambdaQueryWrapper<StudyRecord>()
                        .eq(StudyRecord::getPersonId, personId)
                        .ge(StudyRecord::getStudyDate, start)
                        .le(StudyRecord::getStudyDate, end)
                        .orderByAsc(StudyRecord::getStudyDate)
        );

        return records.stream().map(r -> {
            StudyRecordResponse response = new StudyRecordResponse();
            response.setId(r.getId());
            response.setUserId(user.getId());
            response.setDate(r.getStudyDate());
            response.setDuration(r.getDuration());
            response.setCompletedPomodoros(r.getCompletedPomodoros());
            return response;
        }).toList();
    }

    @Override
    public StudyAnalysisResponse getStudyAnalysis() {
        String personId = getCurrentPersonId();
        User user = userMapper.selectByPersonId(personId);
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND.getCode(), "用户不存在");
        }

        List<StudyRecord> records = studyRecordMapper.selectList(
                new LambdaQueryWrapper<StudyRecord>()
                        .eq(StudyRecord::getPersonId, personId)
                        .orderByAsc(StudyRecord::getStudyDate)
        );

        StudyAnalysisResponse response = new StudyAnalysisResponse();
        int totalDuration = records.stream().mapToInt(r -> r.getDuration() == null ? 0 : r.getDuration()).sum();
        int totalPomodoros = records.stream()
                .mapToInt(r -> r.getCompletedPomodoros() == null ? 0 : r.getCompletedPomodoros()).sum();

        response.setTotalDays(records.size());
        response.setTotalDurationMinutes(totalDuration);
        response.setTotalPomodoros(totalPomodoros);
        response.setAvgDailyMinutes(records.isEmpty() ? 0 : totalDuration / records.size());
        response.setCurrentStreak(user.getConsecutiveDays() == null ? 0 : user.getConsecutiveDays());

        List<StudyAnalysisResponse.DailyItem> dailyList = new ArrayList<>();
        for (StudyRecord r : records) {
            StudyAnalysisResponse.DailyItem item = new StudyAnalysisResponse.DailyItem();
            item.setDate(r.getStudyDate());
            item.setDuration(r.getDuration());
            item.setCompletedPomodoros(r.getCompletedPomodoros());
            dailyList.add(item);
        }
        response.setDailyList(dailyList);
        return response;
    }
}
