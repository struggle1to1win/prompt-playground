package com.playground.module.config.service;

import com.playground.common.exception.BizException;
import com.playground.common.exception.ErrorCode;
import com.playground.module.config.model.Config;
import com.playground.module.config.model.ConfigDTO;
import com.playground.module.config.model.ConfigVO;
import com.playground.module.config.repository.ConfigRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ConfigService {

    private final ConfigRepository configRepository;

    public ConfigService(ConfigRepository configRepository) {
        this.configRepository = configRepository;
    }

    public List<ConfigVO> list() {
        return configRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(ConfigVO::from)
                .toList();
    }

    public ConfigVO get(Long id) {
        Config config = findById(id);
        return ConfigVO.from(config);
    }

    public ConfigVO create(ConfigDTO dto) {
        Config config = new Config();
        config.setName(dto.getName());
        config.setProvider(dto.getProvider());
        config.setApiKey(dto.getApiKey());
        config.setModel(dto.getModel());
        configRepository.save(config);
        return ConfigVO.from(config);
    }

    public ConfigVO update(Long id, ConfigDTO dto) {
        Config config = findById(id);
        config.setName(dto.getName());
        config.setProvider(dto.getProvider());
        config.setApiKey(dto.getApiKey());
        config.setModel(dto.getModel());
        configRepository.save(config);
        return ConfigVO.from(config);
    }

    public void delete(Long id) {
        if (!configRepository.existsById(id)) {
            throw new BizException(ErrorCode.NOT_FOUND, "配置不存在");
        }
        configRepository.deleteById(id);
    }

    public Config findById(Long id) {
        return configRepository.findById(id)
                .orElseThrow(() -> new BizException(ErrorCode.NOT_FOUND, "配置不存在"));
    }

    public Config findByProvider(String provider) {
        Config config = configRepository.findByProvider(provider);
        if (config == null) {
            throw new BizException(ErrorCode.PROVIDER_UNAVAILABLE, "未配置 " + provider + " 的 API Key");
        }
        return config;
    }
}
