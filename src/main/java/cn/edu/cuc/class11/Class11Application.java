package cn.edu.cuc.class11;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class Class11Application {

    public static void main(String[] args) {
        SpringApplication.run(Class11Application.class, args);
    }

}
