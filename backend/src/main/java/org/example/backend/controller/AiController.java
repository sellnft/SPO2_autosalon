package org.example.backend.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.backend.dto.ai.AiChatRequestDto;
import org.example.backend.dto.ai.AiChatResponseDto;
import org.example.backend.dto.ai.RecycleFeeRequestDto;
import org.example.backend.dto.ai.RecycleFeeResponseDto;
import org.example.backend.service.ai.AiService;
import org.example.backend.service.ai.RecycleFeeCalculatorService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AiController {

    private final AiService aiService;
    private final RecycleFeeCalculatorService recycleFeeCalculatorService;

    @PostMapping("/chat")
    public AiChatResponseDto chat(Principal principal, @Valid @RequestBody AiChatRequestDto request) {
        return new AiChatResponseDto(aiService.chat(principal.getName(), request));
    }

    @PostMapping("/recycle-fee")
    public RecycleFeeResponseDto calculateRecycleFee(@Valid @RequestBody RecycleFeeRequestDto request) {
        return recycleFeeCalculatorService.calculate(request);
    }
}
