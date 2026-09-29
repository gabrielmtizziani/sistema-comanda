package com.goup.comandas.auth.service;

import com.goup.comandas.auth.dto.LoginResponse;

public record AuthResult(LoginResponse response, String refreshToken) {
}
