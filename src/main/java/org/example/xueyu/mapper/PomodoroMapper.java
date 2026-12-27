package org.example.xueyu.mapper;

import org.example.xueyu.model.entity.Pomodoro;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;

public interface PomodoroMapper extends BaseMapper<Pomodoro> {

    @Update("""
            UPDATE pomodoro
            SET close_time = #{closeTime}
            WHERE id = #{pomodoroId} AND close_time IS NULL
            """)
    int closeIfOpen(@Param("pomodoroId") Long pomodoroId,
                    @Param("closeTime") LocalDateTime closeTime);
}
