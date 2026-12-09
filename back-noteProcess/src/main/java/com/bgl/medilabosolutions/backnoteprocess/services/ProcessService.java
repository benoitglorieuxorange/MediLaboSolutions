package com.bgl.medilabosolutions.backnoteprocess.services;

import com.bgl.medilabosolutions.backnoteprocess.dto.ProcessRequestDto;
import com.bgl.medilabosolutions.backnoteprocess.dto.ProcessResponseDto;

public interface ProcessService {
    ProcessResponseDto getNote(ProcessRequestDto processRequestDto);
}
