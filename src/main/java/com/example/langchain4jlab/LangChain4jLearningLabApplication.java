package com.example.langchain4jlab;

import com.example.langchain4jlab.config.AppProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(AppProperties.class)
public class LangChain4jLearningLabApplication {

    public static void main(String[] args) {
        SpringApplication.run(LangChain4jLearningLabApplication.class, args);
    }
}
