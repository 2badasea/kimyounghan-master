package com.bada.hello_spring.scopedemo;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * 한 화면(뷰어)을 A·B가 동시에 조회하는 상황 재현.
 *  /scope                   : A·B 화면을 나란히 띄우는 데모 페이지
 *  /scope/singleton/viewer  : ❌ 싱글톤 필드에서 사용자를 꺼냄 → 섞임
 *  /scope/request/viewer    : ✅ request 스코프(프록시)에서 꺼냄 → 안 섞임
 *  /scope/stateless/viewer  : ✅ 필드 없이 파라미터·지역 변수로 → 안 섞임 (가장 단순한 해법)
 */
@Controller
public class ScopeDemoController {

	private final SingletonLoginUser singletonLoginUser;
	private final RequestLoginUser requestLoginUser;
	private final OrderService orderService;

	public ScopeDemoController(SingletonLoginUser singletonLoginUser, RequestLoginUser requestLoginUser,
			OrderService orderService) {
		this.singletonLoginUser = singletonLoginUser;
		this.requestLoginUser = requestLoginUser;
		this.orderService = orderService;
	}

	@GetMapping("/scope")
	public String demo() {
		return "scope/demo";
	}

	@GetMapping("/scope/singleton/viewer")
	public String singletonViewer(@RequestParam String user,
			@RequestParam(defaultValue = "2000") long delay, Model model) {
		return render("❌ 싱글톤 필드", singletonLoginUser, user, delay, model);
	}

	@GetMapping("/scope/request/viewer")
	public String requestViewer(@RequestParam String user,
			@RequestParam(defaultValue = "2000") long delay, Model model) {
		return render("✅ request 스코프", requestLoginUser, user, delay, model);
	}

	@GetMapping("/scope/stateless/viewer")
	public String statelessViewer(@RequestParam String user,
			@RequestParam(defaultValue = "2000") long delay, Model model) {
		orderService.slowQuery(delay);
		String shown = user;                      // 지역 변수 → 스레드(요청)마다 따로
		fill(model, "✅ 무상태(파라미터)", user, shown, "지역 변수 (빈 아님)", "-");
		return "scope/viewer";
	}

	private String render(String mode, LoginUser loginUser, String user, long delay, Model model) {
		orderService.slowQuery(delay);            // 이 사이에 다른 요청이 들어와 setName() 할 수 있다
		String shown = loginUser.getName();       // 지금 그릇에 들어 있는 사용자
		fill(model, mode, user, shown,
				loginUser.getClass().getSimpleName(),          // 주입된 객체 클래스 (프록시면 $$SpringCGLIB$$)
				String.valueOf(loginUser.instanceId()));       // 실제 객체 번호
		return "scope/viewer";
	}

	private void fill(Model model, String mode, String requested, String shown, String beanClass, String instanceId) {
		model.addAttribute("mode", mode);
		model.addAttribute("requested", requested);
		model.addAttribute("shown", shown);
		model.addAttribute("mixed", !requested.equals(shown));
		model.addAttribute("orders", orderService.findOrders(shown));
		model.addAttribute("thread", Thread.currentThread().getName());
		model.addAttribute("beanClass", beanClass);
		model.addAttribute("instanceId", instanceId);
	}
}
