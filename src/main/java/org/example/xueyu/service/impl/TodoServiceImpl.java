package org.example.xueyu.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.example.xueyu.common.exception.BusinessException;
import org.example.xueyu.common.result.PageResult;
import org.example.xueyu.common.result.ResultCode;
import org.example.xueyu.mapper.TodoMapper;
import org.example.xueyu.model.dto.request.todo.TodoCreateRequest;
import org.example.xueyu.model.dto.request.todo.TodoScheduleChange;
import org.example.xueyu.model.dto.request.todo.TodoStatusRequest;
import org.example.xueyu.model.dto.response.todo.TodoCreateResponse;
import org.example.xueyu.model.dto.response.todo.TodoStatusResponse;
import org.example.xueyu.model.entity.Todo;
import org.example.xueyu.service.TodoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class TodoServiceImpl implements TodoService {
    
    @Autowired
    private TodoMapper todoMapper;
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public TodoCreateResponse createTodo(TodoCreateRequest request) {
        // 1. 获取当前用户personId
        String currentPersonId = (String) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        
        // 2. 创建待办任务
        Todo todo = new Todo();
        todo.setPersonId(currentPersonId);
        todo.setTitle(request.getTitle());
        todo.setDescription(request.getDescription());
        todo.setDueDate(request.getDueDate());
        todo.setPriority(request.getPriority());
        todo.setStatus("IN_PROGRESS"); // 默认状态为进行中
        
        // 3. 插入数据库（createTime会自动填充）
        todoMapper.insert(todo);
        
        // 4. 构建响应
        TodoCreateResponse response = new TodoCreateResponse();
        response.setTodoId(todo.getId());
        response.setStatus(todo.getStatus());
        response.setCreateTime(todo.getCreateTime());
        
        return response;
    }

    @Override
    public PageResult<Todo> getTodoList(String status, Integer pageNum, Integer pageSize) {
        // 1. 获取当前用户personId
        String currentPersonId = (String) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        
        // 2. 构建查询条件
        LambdaQueryWrapper<Todo> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Todo::getPersonId, currentPersonId);
        
        // 如果指定了状态，添加状态过滤
        if (status != null && !status.isEmpty()) {
            wrapper.eq(Todo::getStatus, status);
        }
        
        // 按创建时间降序排列
        wrapper.orderByDesc(Todo::getCreateTime);
        
        // 3. 分页查询
        Page<Todo> page = new Page<>(pageNum, pageSize);
        Page<Todo> result = todoMapper.selectPage(page, wrapper);
        
        // 4. 返回分页结果
        return new PageResult<>(result.getTotal(), (int) result.getPages(), (int) result.getCurrent(), (int) result.getSize(), result.getRecords());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public TodoStatusResponse updateTodoStatus(Integer todoId, TodoStatusRequest request) {
        // 1. 获取当前用户personId
        String currentPersonId = (String) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        
        // 2. 查询待办任务
        Todo todo = todoMapper.selectById(todoId);
        if (todo == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "待办任务不存在");
        }
        
        // 3. 校验是否为当前用户的待办任务
        if (!todo.getPersonId().equals(currentPersonId)) {
            throw new BusinessException(ResultCode.FORBIDDEN.getCode(), "无权操作此待办任务");
        }
        
        // 4. 获取新状态
        String newStatus = request.getStatus();
        
        // 5. 根据状态变化处理doneTime
        LocalDateTime doneTime = todo.getDoneTime();
        if ("DONE".equals(newStatus) && !"DONE".equals(todo.getStatus())) {
            // 从 IN_PROGRESS 变为 DONE，记录完成时间
            doneTime = LocalDateTime.now();
        } else if ("IN_PROGRESS".equals(newStatus) && "DONE".equals(todo.getStatus())) {
            // 从 DONE 变为 IN_PROGRESS，清空完成时间
            doneTime = null;
        }
        // 如果状态没有变化，doneTime保持不变
        
        // 6. 更新状态和完成时间
        todo.setStatus(newStatus);
        todo.setDoneTime(doneTime);
        todoMapper.updateById(todo);
        
        // 7. 构建响应
        TodoStatusResponse response = new TodoStatusResponse();
        response.setTodoId(todo.getId());
        response.setNewStatus(newStatus);
        response.setDoneTime(doneTime);
        
        return response;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteTodo(Integer todoId) {
        // 1. 获取当前用户personId
        String currentPersonId = (String) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        
        // 2. 查询待办任务
        Todo todo = todoMapper.selectById(todoId);
        if (todo == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "待办任务不存在");
        }
        
        // 3. 校验是否为当前用户的待办任务
        if (!todo.getPersonId().equals(currentPersonId)) {
            throw new BusinessException(ResultCode.FORBIDDEN.getCode(), "无权删除此待办任务");
        }
        
        // 4. 删除待办任务
        todoMapper.deleteById(todoId);
    }
    
    @Override
    public java.util.List<Todo> getInProgressTodos(String personId) {
        // 构建查询条件：查询指定用户的进行中待办
        LambdaQueryWrapper<Todo> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Todo::getPersonId, personId)
               .eq(Todo::getStatus, "IN_PROGRESS")
               .orderByAsc(Todo::getDueDate); // 按截止日期升序排列
        
        return todoMapper.selectList(wrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public java.util.List<Integer> applyScheduleChanges(java.util.List<TodoScheduleChange> changes) {
        String currentPersonId = (String) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        java.util.List<Integer> updated = new java.util.ArrayList<>();
        if (changes == null || changes.isEmpty()) {
            return updated;
        }
        for (TodoScheduleChange change : changes) {
            if (change == null || change.getTodoId() == null) {
                throw new BusinessException(ResultCode.INVALID_PARAM.getCode(), "待办ID不能为空");
            }
            Todo todo = todoMapper.selectById(change.getTodoId());
            if (todo == null || !currentPersonId.equals(todo.getPersonId())) {
                throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "待办任务不存在");
            }
            if (change.getNewPriority() != null && !change.getNewPriority().isBlank()) {
                todo.setPriority(change.getNewPriority());
            }
            if (change.getNewDescription() != null) {
                todo.setDescription(change.getNewDescription());
            }
            todoMapper.updateById(todo);
            updated.add(todo.getId().intValue());
        }
        return updated;
    }
}
