package com.springstarterkit.security.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;
import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class TokenClaims {

    private String userId;
    private String username;
    private List<String> roles;
    private List<String> permissions;
    private String tokenType;
    private Date issuedAt;
    private Date expiration;
}
