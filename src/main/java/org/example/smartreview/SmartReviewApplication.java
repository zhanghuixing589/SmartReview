package org.example.smartreview;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 中文注释：SmartReviewApplication 属于通用后端模块，作为后端应用的一部分，提供本模块的基础类型或启动入口。
 */
@SpringBootApplication
public class SmartReviewApplication {

    public static void main(String[] args) {
        SpringApplication.run(SmartReviewApplication.class, args);
        System.out.println("Run Successful!!");
    }

}
