package org.example.xueyu;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.mybatis.spring.annotation.MapperScan;

@SpringBootApplication
@MapperScan("org.example.xueyu.mapper")
public class XueyuApplication {

	public static void main(String[] args) {
		SpringApplication.run(XueyuApplication.class, args);
	}

}
