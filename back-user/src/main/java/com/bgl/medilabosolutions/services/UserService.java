package com.bgl.medilabosolutions.services;

import java.util.List;

import com.bgl.medilabosolutions.dto.UserRequestDto;
import com.bgl.medilabosolutions.dto.UserResponseDto;
import com.bgl.medilabosolutions.dto.UserUpdateDto;

public interface UserService {

    UserResponseDto createUser(UserRequestDto dto);
    List<UserResponseDto> getAllUser();
    UserResponseDto getUserById(Long id);
    void deleteUser(Long id);
    UserResponseDto update(Long id, UserUpdateDto dto);
}
