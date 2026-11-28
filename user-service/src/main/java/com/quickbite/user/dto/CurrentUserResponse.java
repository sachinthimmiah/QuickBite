package com.quickbite.user.dto;

public class CurrentUserResponse {

    private String email;
    private String message;

    public CurrentUserResponse() {
    }

    public CurrentUserResponse(String email, String message) {
        this.email = email;
        this.message = message;
    }

    public String getEmail() {
        return email;
    }

    public String getMessage() {
        return message;
    }
}
