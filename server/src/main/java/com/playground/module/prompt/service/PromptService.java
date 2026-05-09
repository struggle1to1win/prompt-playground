package com.playground.module.prompt.service;

import com.playground.common.exception.BizException;
import com.playground.common.exception.ErrorCode;
import com.playground.module.prompt.model.Prompt;
import com.playground.module.prompt.model.PromptDTO;
import com.playground.module.prompt.model.PromptVO;
import com.playground.module.prompt.repository.PromptRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PromptService {

    private final PromptRepository promptRepository;

    public PromptService(PromptRepository promptRepository) {
        this.promptRepository = promptRepository;
    }

    public List<PromptVO> list() {
        return promptRepository.findAllByOrderByUpdatedAtDesc()
                .stream()
                .map(PromptVO::from)
                .toList();
    }

    public PromptVO get(Long id) {
        return PromptVO.from(findById(id));
    }

    public PromptVO create(PromptDTO dto) {
        Prompt prompt = new Prompt();
        copyFields(prompt, dto);
        promptRepository.save(prompt);
        return PromptVO.from(prompt);
    }

    public PromptVO update(Long id, PromptDTO dto) {
        Prompt prompt = findById(id);
        copyFields(prompt, dto);
        promptRepository.save(prompt);
        return PromptVO.from(prompt);
    }

    private void copyFields(Prompt prompt, PromptDTO dto) {
        prompt.setName(dto.getName());
        prompt.setSystemPrompt(dto.getSystemPrompt());
        prompt.setUserPrompt(dto.getUserPrompt());
        prompt.setModelProvider(dto.getModelProvider());
        prompt.setModelName(dto.getModelName());
        prompt.setTemperature(dto.getTemperature());
        prompt.setTopP(dto.getTopP());
        prompt.setMaxTokens(dto.getMaxTokens());
        prompt.setMessages(dto.getMessages());
    }

    public void delete(Long id) {
        if (!promptRepository.existsById(id)) {
            throw new BizException(ErrorCode.NOT_FOUND, "Prompt 不存在");
        }
        promptRepository.deleteById(id);
    }

    /**
     * Auto-save a draft: create if id is null, otherwise update.
     * Used by the frontend "Save Draft" button.
     */
    public PromptVO autoSave(Long id, PromptDTO dto) {
        if (id != null && promptRepository.existsById(id)) {
            return update(id, dto);
        }
        return create(dto);
    }

    private Prompt findById(Long id) {
        return promptRepository.findById(id)
                .orElseThrow(() -> new BizException(ErrorCode.NOT_FOUND, "Prompt 不存在"));
    }
}
