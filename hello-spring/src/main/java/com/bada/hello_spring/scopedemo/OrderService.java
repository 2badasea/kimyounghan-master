package com.bada.hello_spring.scopedemo;

import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

/** 사용자별 주문 내역 (가짜 데이터). 화면에 남의 주문이 보이면 "데이터가 섞인" 것이다. */
@Service
public class OrderService {

	private static final Map<String, List<String>> ORDERS = Map.of(
			"A", List.of("A의 주문 #1001 · 노트북", "A의 주문 #1002 · 마우스"),
			"B", List.of("B의 주문 #2001 · 키보드", "B의 주문 #2002 · 모니터", "B의 주문 #2003 · 의자"));

	public List<String> findOrders(String user) {
		return ORDERS.getOrDefault(user, List.of(user + "의 주문 없음"));
	}

	/** DB 조회가 오래 걸리는 상황 흉내. 이 사이에 다른 요청이 끼어든다. */
	public void slowQuery(long millis) {
		try {
			Thread.sleep(millis);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		}
	}
}
