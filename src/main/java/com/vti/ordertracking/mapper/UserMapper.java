package com.vti.ordertracking.mapper;

import com.vti.ordertracking.dto.response.UserResponse;
import com.vti.ordertracking.entity.User;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface UserMapper {

    UserResponse toResponse(User user);
}
