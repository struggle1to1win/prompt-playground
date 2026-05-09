package com.playground.module.prompt.model;

import java.time.LocalDateTime;

public class PromptVO {

    private Long id;
    private String name;
    private String systemPrompt;
    private String userPrompt;
    private String modelProvider;
    private String modelName;
    private Double temperature;
    private Double topP;
    private Integer maxTokens;
    private String messages;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static PromptVO from(Prompt prompt) {
        PromptVO vo = new PromptVO();
        vo.id = prompt.getId();
        vo.name = prompt.getName();
        vo.systemPrompt = prompt.getSystemPrompt();
        vo.userPrompt = prompt.getUserPrompt();
        vo.modelProvider = prompt.getModelProvider();
        vo.modelName = prompt.getModelName();
        vo.temperature = prompt.getTemperature();
        vo.topP = prompt.getTopP();
        vo.maxTokens = prompt.getMaxTokens();
        vo.messages = prompt.getMessages();
        vo.createdAt = prompt.getCreatedAt();
        vo.updatedAt = prompt.getUpdatedAt();
        return vo;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getSystemPrompt() { return systemPrompt; }
    public void setSystemPrompt(String systemPrompt) { this.systemPrompt = systemPrompt; }

    public String getUserPrompt() { return userPrompt; }
    public void setUserPrompt(String userPrompt) { this.userPrompt = userPrompt; }

    public String getModelProvider() { return modelProvider; }
    public void setModelProvider(String modelProvider) { this.modelProvider = modelProvider; }

    public String getModelName() { return modelName; }
    public void setModelName(String modelName) { this.modelName = modelName; }

    public Double getTemperature() { return temperature; }
    public void setTemperature(Double temperature) { this.temperature = temperature; }

    public Double getTopP() { return topP; }
    public void setTopP(Double topP) { this.topP = topP; }

    public Integer getMaxTokens() { return maxTokens; }
    public void setMaxTokens(Integer maxTokens) { this.maxTokens = maxTokens; }

    public String getMessages() { return messages; }
    public void setMessages(String messages) { this.messages = messages; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
