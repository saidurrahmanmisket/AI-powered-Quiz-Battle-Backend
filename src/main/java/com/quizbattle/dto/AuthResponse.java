package com.quizbattle.dto;

public class AuthResponse {
    private String token;
    private String type = "Bearer";
    private Long id;
    private String username;
    private String email;
    private String role;
    private boolean guest;

    public AuthResponse() {}

    public AuthResponse(String token, Long id, String username, String email, String role, boolean guest) {
        this.token = token;
        this.type = "Bearer";
        this.id = id;
        this.username = username;
        this.email = email;
        this.role = role;
        this.guest = guest;
    }

    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public boolean isGuest() { return guest; }
    public void setGuest(boolean guest) { this.guest = guest; }

    public static class AuthResponseBuilder {
        private String token;
        private Long id;
        private String username;
        private String email;
        private String role;
        private boolean guest;

        public AuthResponseBuilder token(String token) { this.token = token; return this; }
        public AuthResponseBuilder id(Long id) { this.id = id; return this; }
        public AuthResponseBuilder username(String username) { this.username = username; return this; }
        public AuthResponseBuilder email(String email) { this.email = email; return this; }
        public AuthResponseBuilder role(String role) { this.role = role; return this; }
        public AuthResponseBuilder guest(boolean guest) { this.guest = guest; return this; }
        public AuthResponse build() { return new AuthResponse(token, id, username, email, role, guest); }
    }

    public static AuthResponseBuilder builder() { return new AuthResponseBuilder(); }
}
