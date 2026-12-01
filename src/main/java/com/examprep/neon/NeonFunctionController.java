package com.examprep.neon;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/neon/functions")
public class NeonFunctionController {
    private final NeonFunctionService functionService;

    public NeonFunctionController(NeonFunctionService functionService) {
        this.functionService = functionService;
    }

    @GetMapping("/hello")
    public String hello() {
        return functionService.hello();
    }
}
