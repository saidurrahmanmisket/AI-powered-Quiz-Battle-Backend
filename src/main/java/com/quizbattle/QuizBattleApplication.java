package com.quizbattle;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class QuizBattleApplication {
    public static void main(String[] args) {
        SpringApplication.run(QuizBattleApplication.class, args);
    }
}
