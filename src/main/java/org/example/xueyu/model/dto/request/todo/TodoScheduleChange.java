package org.example.xueyu.model.dto.request.todo;

import lombok.Data;

@Data
public class TodoScheduleChange {

    private Integer todoId;
    private String newPriority;
    private String newDescription;
}
