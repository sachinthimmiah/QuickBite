
package com.quickbite.user.dto;

public class LoginResponse {

    private Long id;
    private String name;
    private String email;
    private String token;
    private String tokenType;
    private String role;

    public LoginResponse() {
    }

    public LoginResponse(
            Long id,
            String name,
            String email,
            String token,
            String role) {

        this.id = id;
        this.name = name;
        this.email = email;
        this.token = token;
        this.tokenType = "Bearer";
        this.role=role;
    }

    
    public String getRole() {
		return role;
	}

	public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getToken() {
        return token;
    }

    public String getTokenType() {
        return tokenType;
    }
}
