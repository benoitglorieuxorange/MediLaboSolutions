package com.bgl.back_note.services;

import com.bgl.back_note.dto.ProcessRequestDto;
import com.bgl.back_note.dto.ProcessResponseDto;

public interface ProcessClient {

    ProcessResponseDto send(ProcessRequestDto body);
}
