package com.bgl.medilabosolutions.backcase.services;

import com.bgl.medilabosolutions.backcase.dto.ProcessRequestDto;

public interface ProcessService {

    ProcessRequestDto getCaseById(Long id);
}
