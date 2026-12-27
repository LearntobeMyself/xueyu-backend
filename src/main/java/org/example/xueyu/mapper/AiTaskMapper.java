package org.example.xueyu.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;
import org.example.xueyu.model.entity.AiTask;

import java.time.LocalDateTime;

public interface AiTaskMapper extends BaseMapper<AiTask> {

    @Update("""
            UPDATE ai_task
            SET status = 'RUNNING', started_at = COALESCE(started_at, #{startedAt})
            WHERE request_id = #{requestId} AND status = 'PENDING'
            """)
    int markRunning(@Param("requestId") String requestId,
                    @Param("startedAt") LocalDateTime startedAt);

    @Update("""
            UPDATE ai_task
            SET status = 'FAILED', error_code = #{errorCode}, finished_at = #{finishedAt}
            WHERE request_id = #{requestId} AND status IN ('PENDING', 'RUNNING')
            """)
    int markFailed(@Param("requestId") String requestId,
                   @Param("errorCode") String errorCode,
                   @Param("finishedAt") LocalDateTime finishedAt);

    @Update("""
            UPDATE ai_task
            SET status = 'SUCCESS', result_payload = #{resultPayload}, error_code = NULL,
                started_at = COALESCE(started_at, #{finishedAt}), finished_at = #{finishedAt}
            WHERE request_id = #{requestId}
              AND person_id = #{personId}
              AND type = #{type}
              AND status IN ('PENDING', 'RUNNING')
            """)
    int completeSuccess(@Param("requestId") String requestId,
                        @Param("personId") String personId,
                        @Param("type") String type,
                        @Param("resultPayload") String resultPayload,
                        @Param("finishedAt") LocalDateTime finishedAt);

    @Update("""
            UPDATE ai_task
            SET status = 'TIMEOUT', error_code = 'TASK_TIMEOUT', finished_at = #{now}
            WHERE status IN ('PENDING', 'RUNNING') AND expires_at <= #{now}
            """)
    int expireTimedOut(@Param("now") LocalDateTime now);
}
