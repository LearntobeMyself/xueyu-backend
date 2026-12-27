package org.example.xueyu.controller;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.AbstractWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.example.xueyu.mapper.MlAiAssistantResultMapper;
import org.example.xueyu.model.dto.response.ai.AssistantPollResponse;
import org.example.xueyu.model.dto.response.ai.PendingActionResponse;
import org.example.xueyu.model.entity.MlAiAssistantResult;
import org.example.xueyu.service.AgentActionService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AIControllerResultIsolationTest {

    @Mock
    private MlAiAssistantResultMapper mapper;
    @Mock
    private AgentActionService agentActionService;

    private AIController controller;

    @BeforeEach
    void setUp() {
        TableInfoHelper.initTableInfo(
                new MapperBuilderAssistant(new MybatisConfiguration(), ""), MlAiAssistantResult.class);
        controller = new AIController();
        ReflectionTestUtils.setField(controller, "aiAssistantResultMapper", mapper);
        ReflectionTestUtils.setField(controller, "agentActionService", agentActionService);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("2024091204005", null));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void assistantResultQueryContainsRequestAndCurrentPerson() {
        when(mapper.selectOne(any())).thenAnswer(invocation -> {
            AbstractWrapper<?, ?, ?> wrapper = invocation.getArgument(0);
            String sql = wrapper.getSqlSegment();
            Collection<Object> values = wrapper.getParamNameValuePairs().values();
            assertTrue(sql.contains("request_id"));
            assertTrue(sql.contains("person_id"));
            assertTrue(values.contains("request-1"));
            assertTrue(values.contains("2024091204005"));
            return null;
        });

        controller.getAssistantResult("request-1");
    }

    @Test
    void assistantResultIncludesPendingActionForCurrentUser() {
        MlAiAssistantResult entity = new MlAiAssistantResult();
        entity.setAnswer("请在页面确认");
        when(mapper.selectOne(any())).thenReturn(entity);
        PendingActionResponse pending = new PendingActionResponse();
        pending.setActionId("action-1");
        pending.setType("DELETE_TODO");
        when(agentActionService.findPendingForRequest("request-1", "2024091204005")).thenReturn(pending);

        AssistantPollResponse data = controller.getAssistantResult("request-1").getData();

        assertEquals("请在页面确认", data.getAnswer());
        assertEquals("action-1", data.getPendingAction().getActionId());
    }
}
