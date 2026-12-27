package org.example.xueyu.service;

import org.example.xueyu.model.dto.request.pomodoro.*;
import org.example.xueyu.model.dto.response.pomodoro.*;

public interface PomodoroService {

    /**
     * 11.1 设置番茄钟
     */
    PomodoroSetResponse setPomodoro(PomodoroSetRequest request);

    /**
     * 11.2 关闭番茄钟
     */
    void closePomodoro(PomodoroCloseRequest request);
}
