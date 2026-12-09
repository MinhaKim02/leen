package com.leen.poc;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// 스프링 부트 앱의 시작점. main을 실행하면 내장 톰캣이 8080 포트로 뜬다.
@SpringBootApplication
public class LeenPocApplication {
    public static void main(String[] args) {
        SpringApplication.run(LeenPocApplication.class, args);
    }
}
