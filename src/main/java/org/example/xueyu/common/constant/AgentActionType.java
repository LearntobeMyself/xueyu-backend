package org.example.xueyu.common.constant;

public final class AgentActionType {

    public static final String CREATE_TODO = "CREATE_TODO";
    public static final String COMPLETE_TODO = "COMPLETE_TODO";
    public static final String DELETE_TODO = "DELETE_TODO";
    public static final String BATCH_UPDATE_TODOS = "BATCH_UPDATE_TODOS";

    private AgentActionType() {
    }

    public static String normalize(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String value = raw.trim();
        if (CREATE_TODO.equals(value) || "create_todo".equalsIgnoreCase(value)) {
            return CREATE_TODO;
        }
        if (COMPLETE_TODO.equals(value) || "complete_todo".equalsIgnoreCase(value)) {
            return COMPLETE_TODO;
        }
        if (DELETE_TODO.equals(value) || "delete_todo".equalsIgnoreCase(value)) {
            return DELETE_TODO;
        }
        if (BATCH_UPDATE_TODOS.equals(value) || "batch_update_todos".equalsIgnoreCase(value)) {
            return BATCH_UPDATE_TODOS;
        }
        return null;
    }
}
