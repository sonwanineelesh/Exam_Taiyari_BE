package com.examprep.neon;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ai")
public class NeonAiGatewayController {
    private final NeonAiGatewayService aiGatewayService;

    public NeonAiGatewayController(NeonAiGatewayService aiGatewayService) {
        this.aiGatewayService = aiGatewayService;
    }

    @GetMapping("/models")
    public JsonNode listModels() {
        return aiGatewayService.listModels();
    }

    @PostMapping("/chat")
    public JsonNode chat(@Valid @RequestBody ChatRequest request) {
        return aiGatewayService.chat(request.model(), request.message());
    }

    public record ChatRequest(
        @NotBlank String model,
        @NotBlank @Size(max = 8000) String message
    ) {
    }
}
