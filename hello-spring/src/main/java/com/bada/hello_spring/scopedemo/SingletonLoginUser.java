package com.bada.hello_spring.scopedemo;

import org.springframework.stereotype.Component;

/**
 * ❌ 스코프를 안 적으면 싱글톤. 서버가 뜰 때 1개 만들어지고 모든 요청이 같이 쓴다.
 * name 필드가 요청 A·B 사이에서 공유된다 → 덮어쓰기가 일어난다.
 */
@Component
public class SingletonLoginUser extends LoginUser {
}
