package org.example.xueyu.service.impl;

import org.example.xueyu.common.exception.BusinessException;
import org.example.xueyu.common.result.ResultCode;
import org.example.xueyu.mapper.PomodoroMapper;
import org.example.xueyu.service.impl.PointsServiceImpl;
import org.example.xueyu.model.dto.request.pomodoro.PomodoroCloseRequest;
import org.example.xueyu.model.dto.request.pomodoro.PomodoroSetRequest;
import org.example.xueyu.model.dto.response.pomodoro.PomodoroSetResponse;
import org.example.xueyu.model.entity.Pomodoro;
import org.example.xueyu.service.PomodoroService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;

@Service
public class PomodoroServiceImpl implements PomodoroService {
    
    @Autowired
    private PomodoroMapper pomodoroMapper;

    @Autowired
    private PointsServiceImpl pointsService;
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public PomodoroSetResponse setPomodoro(PomodoroSetRequest request) {
        // 1. 获取当前用户personId
        String currentPersonId = (String) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        
        // 2. 创建番茄钟记录
        Pomodoro pomodoro = new Pomodoro();
        pomodoro.setPersonId(currentPersonId);
        pomodoro.setDuration(request.getDuration());
        pomodoro.setBreakDuration(request.getBreakDuration());
        pomodoro.setStartTime(LocalDateTime.now());
        // closeTime初始为null，表示番茄钟正在进行中
        
        // 3. 插入数据库
        pomodoroMapper.insert(pomodoro);
        
        // 4. 构建响应
        PomodoroSetResponse response = new PomodoroSetResponse();
        response.setPomodoroId(pomodoro.getId());
        response.setStartTime(pomodoro.getStartTime());
        response.setDuration(pomodoro.getDuration());
        response.setBreakDuration(pomodoro.getBreakDuration());
        
        return response;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void closePomodoro(PomodoroCloseRequest request) {
        // 1. 获取当前用户personId
        String currentPersonId = (String) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        
        // 2. 查询番茄钟记录
        Pomodoro pomodoro = pomodoroMapper.selectById(request.getPomodoroId());
        if (pomodoro == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "番茄钟不存在");
        }
        
        // 3. 校验是否为当前用户的番茄钟
        if (!pomodoro.getPersonId().equals(currentPersonId)) {
            throw new BusinessException(ResultCode.FORBIDDEN.getCode(), "无权操作此番茄钟");
        }
        
        // 4. 校验番茄钟是否已经关闭
        if (pomodoro.getCloseTime() != null) {
            throw new BusinessException(ResultCode.BUSINESS_CONFLICT.getCode(), "该番茄钟已关闭，不可重复关闭");
        }
        
        // 5. 记录关闭时间
        LocalDateTime closeTime = LocalDateTime.now();
        int closed = pomodoroMapper.closeIfOpen(pomodoro.getId(), closeTime);
        if (closed != 1) {
            throw new BusinessException(ResultCode.BUSINESS_CONFLICT.getCode(), "该番茄钟已关闭，不可重复关闭");
        }
        pomodoro.setCloseTime(closeTime);
        
        // 6. 根据番茄钟学习时长增加积分：每10分钟加1分，未满10分钟不加分
        Duration studyDuration = Duration.between(pomodoro.getStartTime(), closeTime);
        long totalMinutes = studyDuration.toMinutes();
        if (totalMinutes >= 10) {
            pointsService.changePoints(
                    currentPersonId,
                    (int) (totalMinutes / 10),
                    "番茄钟学习" + totalMinutes + "分钟",
                    "POMODORO_CLOSE:" + pomodoro.getId(),
                    true);
        }
    }
}
