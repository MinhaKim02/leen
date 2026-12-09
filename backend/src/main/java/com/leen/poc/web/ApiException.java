package com.leen.poc.web;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

// 서비스에서 던지는 오류를 HTTP 상태로 바로 바꾼다
public final class ApiException {
    public static ResponseStatusException notFound(String what) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, what + "을(를) 찾을 수 없어요");
    }
    public static ResponseStatusException conflict(String why) {
        return new ResponseStatusException(HttpStatus.CONFLICT, why);
    }
    public static ResponseStatusException badRequest(String why) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, why);
    }
    private ApiException() {}
}
