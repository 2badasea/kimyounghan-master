package com.bada.hello_spring.scopedemo;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 요청이 들어오면 "로그인 사용자"를 채워 넣는 인터셉터 (레거시: 인터셉터에서 authedAccount.auth(user)).
 * 인터셉터 자체도 싱글톤이다. 데모라서 로그인 대신 ?user=A 파라미터를 로그인 사용자로 본다.
 */
@Component
public class LoginUserInterceptor implements HandlerInterceptor {

	private final SingletonLoginUser singletonLoginUser;
	private final RequestLoginUser requestLoginUser;   // 실제로는 프록시가 주입된다

	public LoginUserInterceptor(SingletonLoginUser singletonLoginUser, RequestLoginUser requestLoginUser) {
		this.singletonLoginUser = singletonLoginUser;
		this.requestLoginUser = requestLoginUser;
	}

	@Override
	public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
		String user = request.getParameter("user");
		if (user == null || user.isBlank()) {
			return true;
		}
		String uri = request.getRequestURI();
		if (uri.startsWith("/scope/singleton")) {
			singletonLoginUser.setName(user);   // 모든 요청이 같은 객체에 씀
		} else if (uri.startsWith("/scope/request")) {
			requestLoginUser.setName(user);     // 이번 요청 전용 객체에 씀
		}
		return true;
	}
}
