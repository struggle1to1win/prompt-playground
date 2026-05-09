package com.playground.module.prompt.model;

import jakarta.validation.constraints.NotBlank;

public class PromptDTO {

    @NotBlank(message = "名称不能为空")
    private String name;
    private String systemPrompt;

    private String userPrompt;
    private String modelProvider;
    private String modelName;
    private Double temperature;
    private Double topP;
    private Integer maxTokens;
    private String messages;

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
}
