package org.example.xueyu.model.dto.kafka;

import lombok.Data;

import java.io.Serializable;
import java.util.Map;

@Data
public class AgentActionIntent implements Serializable {
    private static final long serialVersionUID = 1L;

    private String type;
    private Map<String, Object> payload;
    private String summary;
}
