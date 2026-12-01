package com.bada.hello_spring.scopedemo;

import org.springframework.context.annotation.Scope;
import org.springframework.context.annotation.ScopedProxyMode;
import org.springframework.stereotype.Component;
import org.springframework.web.context.WebApplicationContext;

/**
 * ✅ request 스코프: HTTP 요청마다 새 객체, 응답이 끝나면 소멸.
 * proxyMode = TARGET_CLASS: 싱글톤(인터셉터·컨트롤러)에 주입할 때는 가짜 프록시 1개가 들어가고,
 * 메서드를 부를 때마다 "지금 이 스레드가 처리 중인 요청"의 진짜 객체를 찾아 위임한다.
 * (레거시 AuthedAccount 와 같은 설정. @RequestScope 한 줄로 줄여 쓸 수도 있다)
 */
@Component
@Scope(value = WebApplicationContext.SCOPE_REQUEST, proxyMode = ScopedProxyMode.TARGET_CLASS)
public class RequestLoginUser extends LoginUser {
}
