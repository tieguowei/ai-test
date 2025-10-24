package com.xiaoju.framework;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
// import com.baijia.cas.client.boot.configuration.EnableCasClient; // 已注释，使用简单登录

/**
 * 启动类
 *
 * @author didi
 * @date 2020/11/26
 */
@SpringBootApplication
// @EnableCasClient // 已注释，使用简单登录
public class CaseServerApplication {

	public static void main(String[] args) {
		SpringApplication.run(CaseServerApplication.class, args);
	}

}
