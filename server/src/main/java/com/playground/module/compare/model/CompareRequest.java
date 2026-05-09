package com.playground.module.compare.model;

import jakarta.validation.constraints.NotEmpty;
import java.util.List;
import java.util.Map;

public class CompareRequest {

    @NotEmpty(message = "至少选择一个 Provider")
    private List<String> providers;

    private String systemPrompt;
    private String userPrompt;

    private Map<String, String> systemPrompts;
    private Map<String, String> userPrompts;

    private List<CompareVariant> variants;

    private List<Map<String, String>> history;

    private double temperature = 0.7;
    private double topP = 1.0;
    private int maxTokens = 4096;

    public List<String> getProviders() { return providers; }
    public void setProviders(List<String> providers) { this.providers = providers; }

    public String getSystemPrompt() { return systemPrompt; }
    public void setSystemPrompt(String systemPrompt) { this.systemPrompt = systemPrompt; }

    public String getUserPrompt() { return userPrompt; }
    public void setUserPrompt(String userPrompt) { this.userPrompt = userPrompt; }

    public Map<String, String> getSystemPrompts() { return systemPrompts; }
    public void setSystemPrompts(Map<String, String> systemPrompts) { this.systemPrompts = systemPrompts; }

    public Map<String, String> getUserPrompts() { return userPrompts; }
    public void setUserPrompts(Map<String, String> userPrompts) { this.userPrompts = userPrompts; }

    public List<Map<String, String>> getHistory() { return history; }
    public void setHistory(List<Map<String, String>> history) { this.history = history; }

    public List<CompareVariant> getVariants() { return variants; }
    public void setVariants(List<CompareVariant> variants) { this.variants = variants; }

    public double getTemperature() { return temperature; }
    public void setTemperature(double temperature) { this.temperature = temperature; }

    public double getTopP() { return topP; }
    public void setTopP(double topP) { this.topP = topP; }

    public int getMaxTokens() { return maxTokens; }
    public void setMaxTokens(int maxTokens) { this.maxTokens = maxTokens; }

    public static class CompareVariant {
        private String key;
        private String provider;
        private String systemPrompt;
        private String userPrompt;
        private List<Map<String, String>> history;

        public String getKey() { return key; }
        public void setKey(String key) { this.key = key; }

        public String getProvider() { return provider; }
        public void setProvider(String provider) { this.provider = provider; }

        public String getSystemPrompt() { return systemPrompt; }
        public void setSystemPrompt(String systemPrompt) { this.systemPrompt = systemPrompt; }

        public String getUserPrompt() { return userPrompt; }
        public void setUserPrompt(String userPrompt) { this.userPrompt = userPrompt; }

        public List<Map<String, String>> getHistory() { return history; }
        public void setHistory(List<Map<String, String>> history) { this.history = history; }
    }
}
