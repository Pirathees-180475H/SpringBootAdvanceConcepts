package com.advance.springboot.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

// Helper class for password testing
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TestPasswordRequest {
    private String rawPassword;
    private String encodedPassword;

    public String getRawPassword() { return rawPassword; }
    public void setRawPassword(String rawPassword) { this.rawPassword = rawPassword; }
    public String getEncodedPassword() { return encodedPassword; }
    public void setEncodedPassword(String encodedPassword) { this.encodedPassword = encodedPassword; }
}
