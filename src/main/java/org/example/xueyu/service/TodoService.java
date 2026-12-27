package org.example.xueyu.service;

import org.example.xueyu.common.result.PageResult;
import org.example.xueyu.model.dto.request.todo.*;
import org.example.xueyu.model.dto.response.todo.*;
import org.example.xueyu.model.entity.Todo;

public interface TodoService {

    /**
     * 8.1 新增待办任务
     */
    TodoCreateResponse createTodo(TodoCreateRequest request);

    /**
     * 8.2 查询待办任务列表
     */
    PageResult<Todo> getTodoList(String status, Integer pageNum, Integer pageSize);

    /**
     * 8.3 修改待办任务状态
     */
    TodoStatusResponse updateTodoStatus(Integer todoId, TodoStatusRequest request);

    /**
     * 8.4 删除待办任务
     */
    void deleteTodo(Integer todoId);
    
    /**
     * 查询用户进行中的待办事项（用于 ML 建议）
     * @param personId 用户ID
     * @return 进行中的待办列表
     */
    java.util.List<org.example.xueyu.model.entity.Todo> getInProgressTodos(String personId);

    /**
     * Agent 确认后批量调整待办优先级和描述，不对外暴露独立编辑接口。
     */
    java.util.List<Integer> applyScheduleChanges(java.util.List<TodoScheduleChange> changes);
}
