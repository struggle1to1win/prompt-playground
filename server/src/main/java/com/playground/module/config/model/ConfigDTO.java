package com.playground.module.config.model;

import jakarta.validation.constraints.NotBlank;

public class ConfigDTO {

    @NotBlank(message = "名称不能为空")
    private String name;

    @NotBlank(message = "Provider 不能为空")
    private String provider;

    @NotBlank(message = "API Key 不能为空")
    private String apiKey;

    @NotBlank(message = "模型不能为空")
    private String model;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getProvider() { return provider; }
    public void setProvider(String provider) { this.provider = provider; }

    public String getApiKey() { return apiKey; }
    public void setApiKey(String apiKey) { this.apiKey = apiKey; }

    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }
}
