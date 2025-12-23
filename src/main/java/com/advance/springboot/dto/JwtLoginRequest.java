package com.advance.springboot.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
//we can use UserAuth also, just separate new DTO
public class JwtLoginRequest {
    private String username;
    private String password;

}
