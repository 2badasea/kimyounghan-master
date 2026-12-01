package com.bada.hello_spring.scopedemo;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class ScopeDemoWebConfig implements WebMvcConfigurer {

	private final LoginUserInterceptor loginUserInterceptor;

	public ScopeDemoWebConfig(LoginUserInterceptor loginUserInterceptor) {
		this.loginUserInterceptor = loginUserInterceptor;
	}

	@Override
	public void addInterceptors(InterceptorRegistry registry) {
		registry.addInterceptor(loginUserInterceptor).addPathPatterns("/scope/**");
	}
}
