package org.example.xueyu.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.example.xueyu.mapper.PomodoroMapper;
import org.example.xueyu.mapper.ReservationMapper;
import org.example.xueyu.model.dto.response.calendar.CalendarResponse;
import org.example.xueyu.model.entity.Pomodoro;
import org.example.xueyu.model.entity.Reservation;
import org.example.xueyu.service.CalendarService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class CalendarServiceImpl implements CalendarService {
    
    @Autowired
    private ReservationMapper reservationMapper;
    
    @Autowired
    private PomodoroMapper pomodoroMapper;
    
    @Override
    public CalendarResponse getCalendar() {
        // 1. 获取当前用户personId
        String currentPersonId = (String) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        
        // 2. 查询所有有学习记录的日期（从预约签退记录和番茄钟记录中获取）
        Set<String> studyDates = new HashSet<>();
        
        // 2.1 从预约记录中获取有签退的日期（表示完成了学习）
        LambdaQueryWrapper<Reservation> reservationWrapper = new LambdaQueryWrapper<>();
        reservationWrapper.eq(Reservation::getPersonId, currentPersonId)
                         .isNotNull(Reservation::getCheckOutTime); // 有签退记录
        List<Reservation> reservations = reservationMapper.selectList(reservationWrapper);
        for (Reservation r : reservations) {
            if (r.getCheckOutTime() != null) {
                studyDates.add(r.getCheckOutTime().toLocalDate().format(DateTimeFormatter.ofPattern("yyyy-MM-dd")));
            }
        }
        
        // 2.2 从番茄钟记录中获取有完成时间的日期
        LambdaQueryWrapper<Pomodoro> pomodoroWrapper = new LambdaQueryWrapper<>();
        pomodoroWrapper.eq(Pomodoro::getPersonId, currentPersonId)
                      .isNotNull(Pomodoro::getCloseTime); // 有关闭时间
        List<Pomodoro> pomodoros = pomodoroMapper.selectList(pomodoroWrapper);
        for (Pomodoro p : pomodoros) {
            if (p.getCloseTime() != null) {
                studyDates.add(p.getCloseTime().toLocalDate().format(DateTimeFormatter.ofPattern("yyyy-MM-dd")));
            }
        }
        
        // 3. 转换为排序的列表
        List<String> dates = studyDates.stream()
                                      .sorted()
                                      .collect(Collectors.toList());
        
        // 4. 计算连续打卡天数
        Integer consecutiveDays = calculateConsecutiveDays(dates);
        
        // 5. 构建响应
        CalendarResponse response = new CalendarResponse();
        response.setDates(dates);
        response.setConsecutiveDays(consecutiveDays);
        
        return response;
    }
    
    /**
     * 计算连续打卡天数
     * 从今天开始往前推算，统计连续的打卡日期
     */
    private Integer calculateConsecutiveDays(List<String> dates) {
        if (dates == null || dates.isEmpty()) {
            return 0;
        }
        
        // 将字符串日期转换为LocalDate并排序（降序）
        List<LocalDate> dateList = dates.stream()
                                       .map(d -> LocalDate.parse(d, DateTimeFormatter.ofPattern("yyyy-MM-dd")))
                                       .sorted(Comparator.reverseOrder())
                                       .collect(Collectors.toList());
        
        // 从今天开始检查连续性
        LocalDate today = LocalDate.now();
        int consecutiveDays = 0;
        LocalDate checkDate = today;
        
        for (LocalDate date : dateList) {
            if (date.isEqual(checkDate)) {
                consecutiveDays++;
                checkDate = checkDate.minusDays(1); // 检查前一天
            } else if (date.isBefore(checkDate)) {
                // 出现断层，停止计算
                break;
            }
            // 如果date在checkDate之后，跳过（可能是未来的日期）
        }
        
        return consecutiveDays;
    }
}
