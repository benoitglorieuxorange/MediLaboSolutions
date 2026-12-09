package com.bgl.medilabosolutions.backcase.controller;


import com.bgl.medilabosolutions.backcase.services.ProcessService;
import com.bgl.medilabosolutions.backcase.dto.ProcessRequestDto;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/process")
public class ProcessController {

    private final ProcessService processService;

    public ProcessController(ProcessService processService) {
        this.processService = processService;
    }

    @GetMapping("/{id}")
    public ProcessRequestDto getCaseById(@PathVariable Long id) {
        return processService.getCaseById(id);
    }

}
