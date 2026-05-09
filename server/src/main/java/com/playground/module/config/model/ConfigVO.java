package com.playground.module.config.model;

import java.time.LocalDateTime;

public class ConfigVO {

    private Long id;
    private String name;
    private String provider;
    private String apiKey;    // masked
    private String model;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static ConfigVO from(Config config) {
        ConfigVO vo = new ConfigVO();
        vo.id = config.getId();
        vo.name = config.getName();
        vo.provider = config.getProvider();
        vo.model = config.getModel();
        vo.createdAt = config.getCreatedAt();
        vo.updatedAt = config.getUpdatedAt();
        String key = config.getApiKey();
        if (key != null && key.length() > 8) {
            vo.apiKey = key.substring(0, 4) + "****" + key.substring(key.length() - 4);
        } else if (key != null) {
            vo.apiKey = "****";
        }
        return vo;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getProvider() { return provider; }
    public void setProvider(String provider) { this.provider = provider; }

    public String getApiKey() { return apiKey; }
    public void setApiKey(String apiKey) { this.apiKey = apiKey; }

    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
