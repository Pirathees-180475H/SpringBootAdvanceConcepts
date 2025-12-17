package com.advance.springboot.dto;

import com.advance.springboot.anotations.FirstNameStartsWith;

public class UserDTO {

    @FirstNameStartsWith('A')
    private String firstName;

    public UserDTO() {
    }

    public UserDTO(String firstName) {
        this.firstName = firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }
}
