package org.example.xueyu.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.example.xueyu.model.entity.AgentAction;

@Mapper
public interface AgentActionMapper extends BaseMapper<AgentAction> {

    @Select("SELECT * FROM agent_action WHERE action_id = #{actionId} FOR UPDATE")
    AgentAction selectByIdForUpdate(@Param("actionId") String actionId);

    @Select("SELECT * FROM agent_action WHERE request_id = #{requestId}")
    AgentAction selectByRequestId(@Param("requestId") String requestId);
}
