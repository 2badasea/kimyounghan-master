package com.bada.hello_spring.scopedemo;

/**
 * 로그인 사용자 정보를 담는 그릇 (레거시 프로젝트의 AuthedAccount 역할).
 * 같은 코드를 두 가지 스코프로 등록해서 비교한다.
 *  - SingletonLoginUser : 스코프 지정 없음 → 싱글톤 (서버 전체에 1개)
 *  - RequestLoginUser   : request 스코프 + 프록시 → 요청마다 1개
 */
public abstract class LoginUser {

	private String name = "(없음)";

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	/** 실제 객체 번호. 프록시를 거쳐 호출해도 this 는 진짜 객체라서, 요청마다 같은지/다른지 확인할 수 있다. */
	public int instanceId() {
		return System.identityHashCode(this);
	}
}
