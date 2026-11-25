# 보충 발표 2 — HTTP 메서드·상태 코드, 실무 코드에서는 어떻게 쓰나

> 분량: PDF 2쪽 · 발표 약 5분 · 대상: 최신 부트 프로젝트(Spring Boot 3.5, Java 17, React + jQuery 화면)
> 실무 코드: 부트 프로젝트 **실제 코드**(일부 생략, 폐업한 회사 프로젝트라 공개 가능 — 2026-11-17 사용자 확인)
> 연결 강의: HTTP 웹 기본 지식 4장(API URI 설계 9쪽, 안전·멱등 39~44쪽) · 5장(API 설계 16쪽, 컨트롤 URI 22·24쪽) · 6장(201 8쪽, 401 30쪽, 403 31쪽)

---

## PDF 1쪽 — 메서드와 URI: 강의 vs 실무

### 제목
**같은 프로젝트 안의 두 가지 API 설계**

### 표 — 등록·조회·수정·삭제를 어떻게 표현했나

| 기능 | 강의 (5장 16쪽) | 실무 A — 초기에 만든 API | 실무 B — 나중에 만든 API |
|---|---|---|---|
| 목록 | `GET /members` | `GET /api/item/getItemList` | `GET /api/admin/businessTrip/list` |
| 단건 조회 | `GET /members/{id}` | `GET /api/item/getItemInfo/{id}` | `GET /api/admin/businessTrip/{id}` |
| 등록 | `POST /members` → **201** | `POST /api/item/saveItem` → 200 | `POST /api/admin/businessTrip` → **201** |
| 수정 | `PATCH /members/{id}` | `POST /api/item/saveItem` (등록과 같은 URI) | `PATCH /api/admin/businessTrip/{id}` |
| 삭제 | `DELETE /members/{id}` | `DELETE /api/item/deleteItem` (+ 바디에 id 목록) | `DELETE /api/admin/businessTrip` (+ 바디에 id 목록) |

- **A**: URI에 동사(`get`, `save`, `delete`)가 들어감 → 강의가 말한 "리소스와 행위 분리"(4장 9쪽)가 안 됨
- **B**: 리소스는 URI(`/businessTrip/{id}`), 행위는 메서드(GET·POST·PATCH·DELETE)로 분리 → 강의 설계와 같음
- 둘 다 쓰는 예외: 여러 건 삭제처럼 메서드로 표현하기 애매한 작업 → 바디로 목록 전달 또는 컨트롤 URI(5장 22·24쪽)

### 코드 — 실무 A: 등록·수정을 한 URI로 (`ItemController`)

```java
// 품목 등록/수정
@PostMapping(value = "/saveItem")
public ResponseEntity<ResMessage<?>> saveItem(
        @RequestBody ItemDTO.SaveItemData saveItemData,
        @AuthenticationPrincipal CustomUserDetails user) {
    ResMessage<?> resMessage = itemService.saveItem(saveItemData, user);
    return ResponseEntity.ok(resMessage);              // 등록이어도 200
}
```

### 코드 — 실무 B: 등록 201, 수정 PATCH (`BusinessTripController`)

```java
@PostMapping                                           // POST /api/admin/businessTrip
public ResponseEntity<ResMessage<Long>> create(
        @RequestPart("createReq") @Valid BusinessTripDTO.CreateReq req,
        @RequestPart(value = "files", required = false) List<MultipartFile> files,
        @AuthenticationPrincipal CustomUserDetails user) {
    Long savedId = businessTripService.create(req, files, user);
    return ResponseEntity.status(HttpStatus.CREATED)   // 201
            .body(new ResMessage<>(201, "등록 성공", savedId));
}

@PatchMapping("/{id}")                                 // PATCH /api/admin/businessTrip/{id}
public ResponseEntity<ResMessage<Void>> update(@PathVariable Long id, ...) {
    businessTripService.update(id, req, files, user);
    return ResponseEntity.ok(new ResMessage<>(200, "수정 성공", null));
}
```
- 첨부파일이 있어 `@RequestPart` = `multipart/form-data` (5장 11쪽)

### 코드 — 메서드별 권한 (`CustomSecurityConfig`)

```java
// DELETE는 무조건 ADMIN만 허용
.requestMatchers(HttpMethod.DELETE, "/api/**").hasRole("ADMIN")
// /api/admin/** 경로의 쓰기 요청(POST·PATCH·PUT)은 ADMIN만 허용
// GET은 제외 — 조회는 인증된 사용자 전체에 허용
.requestMatchers(HttpMethod.POST,  "/api/admin/**").hasRole("ADMIN")
.requestMatchers(HttpMethod.PATCH, "/api/admin/**").hasRole("ADMIN")
.requestMatchers(HttpMethod.PUT,   "/api/admin/**").hasRole("ADMIN")
```
→ 리소스를 바꾸지 않는 **안전한 메서드(GET)** 는 열고, 바꾸는 메서드만 관리자에게 (4장 41쪽 "안전")

---

## PDF 2쪽 — 예외를 상태 코드로 바꾸는 곳

### 표 — 전역 예외 처리기(`@RestControllerAdvice`)의 매핑

| 예외 | 상태 코드 | 의미 (6장) |
|---|---|---|
| `@Valid` 검증 실패 · JSON 형식 오류 · 업무 규칙 위반(`IllegalArgumentException`) | **400** | 클라이언트 요청이 잘못됨 |
| 관리자 정보 수정 시도 등 커스텀 예외 | **403** | 인증은 됐지만 권한 없음 |
| 엔티티·파일 없음 | **404** | 리소스 없음 |
| 업로드 크기 초과 | **413** | 요청 바디가 너무 큼 |
| 그 밖의 모든 예외 | **500** | 서버 오류 (최종 방패) |

```java
@RestControllerAdvice(annotations = RestController.class)
public class GlobalApiExceptionHandler {

    // 1) Bean Validation (@Valid) 실패 → 400
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ResMessage<Object>> handleValidation(MethodArgumentNotValidException ex) {
        String msg = ex.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining(", "));
        return ResponseEntity.badRequest().body(new ResMessage<>(-1, msg, null));
    }

    // 4) EntityNotFoundException → 404
    @ExceptionHandler(EntityNotFoundException.class)
    public ResponseEntity<ResMessage<Object>> handleNotFound(EntityNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ResMessage<>(-1, ex.getMessage(), null));
    }

    // 8) 최종 방패 → 500
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ResMessage<Object>> handleApiException(Exception exception) {
        log.error("[GlobalApiExceptionHandler] 예외메시지: {}", exception.getMessage(), exception);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ResMessage<>(-1, "서버 오류가 발생했습니다.", null));
    }
}
```

### 401·403은 컨트롤러 앞(시큐리티 필터)에서 (`CustomSecurityConfig`)
- 시큐리티 필터는 컨트롤러보다 **먼저** 실행 → `@RestControllerAdvice` 가 못 잡음 → 따로 처리

```java
// 로그인 안 됨
if (uri.startsWith("/api/")) {
    // API 요청에 리다이렉트를 보내면 React가 HTML을 받아 처리할 수 없으므로 JSON 401 반환
    response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
    response.getWriter().write("{\"code\":-1,\"msg\":\"인증이 필요합니다.\",\"data\":null}");
} else {
    response.sendRedirect("/member/login?redirect=" + encodedUri + "&required=1");   // 302
}
// 권한 없음 → response.setStatus(HttpServletResponse.SC_FORBIDDEN) + JSON
```

### 화면 쪽은 상태 코드로 분기 (React `adminFetch`)

```js
if (!res.ok) {
  // 미인증(401): 세션 만료 또는 미로그인 → 백엔드 로그인 페이지로 강제 이동
  if (res.status === 401) {
    const currentPath = window.location.pathname + window.location.search;
    window.location.href = '/member/login?redirect=' + encodeURIComponent(currentPath) + '&required=1';
    throw new Error('Unauthorized');
  }
  const err = new Error(`HTTP ${res.status}`);
  err.status = res.status;
  throw err;
}
if (res.status === 204) return null;   // 204 No Content는 null 반환
```
→ jQuery 공통 함수도 400·401·403·404·500·503 을 상태 코드별 메시지로 보여 줌

### 강의와 비교해 볼 점
- **201에 `Location` 헤더 없음** — 강의(6장 8쪽)는 생성된 리소스를 `Location` 으로 알려 줌. 실무는 바디에 id를 담음
- **401에 `WWW-Authenticate` 헤더 없음** — 강의(30쪽)는 함께 보내라고 함. 세션·폼 로그인 서비스는 보통 생략
- **상태 코드 + 바디의 `code` 두 군데에 결과 표시** — 화면이 바디 `code`만 보면 HTTP 상태 코드의 의미가 약해짐

---

## 대본 (약 5분)

**[1쪽 · 제목]**
> 강의에서 실무와 가장 밀접한 부분이 HTTP 메서드와 상태 코드라서, 최신 부트 프로젝트 코드로 어떻게 쓰이는지 보충하겠습니다.
> 코드는 실무 부트 프로젝트의 실제 코드이고, 길어서 일부만 잘랐습니다.

**[1쪽 · 표]**
> 표는 같은 프로젝트 안에 있는 두 가지 API를 강의와 나란히 놓은 겁니다.
> 맨 왼쪽이 강의 5장의 회원 API입니다. 목록과 등록은 `/members`, 조회·수정·삭제는 `/members/{id}`, 행위는 GET·POST·PATCH·DELETE 메서드로 구분했죠.
> 가운데 실무 A는 초기에 만든 API입니다. `getItemList`, `saveItem`, `deleteItem` 처럼 URI에 동사가 들어가 있고, 등록과 수정을 `saveItem` 하나로 처리합니다. 응답도 등록인데 200입니다.
> 4장에서 URI는 리소스만 식별하고 행위는 메서드로 분리하라고 했는데, A는 그게 섞여 있는 형태입니다.
> 오른쪽 실무 B는 나중에 만든 API인데, 강의 설계와 거의 같습니다. 조회는 `GET /{id}`, 등록은 `POST` 에 201, 수정은 `PATCH /{id}` 입니다.
> 같은 프로젝트에서도 언제 만들었느냐에 따라 이렇게 달라지는 게 실무에서 흔한 모습입니다.
> 다만 B도 여러 건 삭제는 `DELETE` 에 바디로 id 목록을 보냅니다. 메서드 하나로 표현하기 애매한 작업은 강의 5장의 컨트롤 URI처럼 타협하는 경우가 많습니다.

**[1쪽 · 등록 코드]**
> 먼저 A의 `saveItem` 코드입니다. 주석에 "등록/수정"이라고 되어 있고, 한 메서드가 두 가지를 다 처리합니다. 그래서 등록인지 수정인지와 상관없이 `ResponseEntity.ok`, 200을 돌려줍니다.
> 다음은 B의 등록과 수정입니다. 등록은 `ResponseEntity.status(HttpStatus.CREATED)` 로 201을 돌려주고, 수정은 `PATCH` 에 200을 돌려줍니다.
> 참고로 B는 첨부파일이 있어서 `@RequestBody` 대신 `@RequestPart` 를 씁니다. 5장에서 본 `multipart/form-data` 형식입니다.
> PATCH를 쓴 이유는 4장에서 본 것처럼, 전체를 갈아끼우는 PUT이 아니라 바뀐 부분만 고치기 때문입니다.

**[1쪽 · 권한 코드]**
> 그리고 시큐리티 설정에서 메서드별로 권한을 나눈 부분이 있습니다. 삭제와 관리자 쪽 쓰기 요청은 관리자만 허용합니다.
> 강의 4장에서 GET은 리소스를 바꾸지 않는 안전한 메서드라고 했죠. 그래서 조회는 열어 두고, 리소스를 바꾸는 메서드만 막는 겁니다.

**[2쪽 · 예외 표]**
> 다음은 예외를 상태 코드로 바꾸는 곳입니다. 컨트롤러마다 try-catch를 쓰지 않고, `@RestControllerAdvice` 한 곳에서 예외 종류별로 상태 코드를 정합니다.
> 입력값 검증 실패나 JSON 형식 오류, 업무 규칙 위반은 클라이언트 잘못이니 400, 권한 문제는 403, 데이터가 없으면 404, 파일이 너무 크면 413, 나머지는 전부 500으로 내려갑니다.
> 6장의 4xx는 클라이언트 오류, 5xx는 서버 오류라는 구분을 그대로 코드로 옮긴 거라고 보시면 됩니다.

**[2쪽 · 401·403]**
> 그런데 로그인과 권한 오류는 이 처리기가 못 잡습니다. 스프링 시큐리티는 컨트롤러보다 앞에 있는 필터에서 동작하기 때문입니다.
> 그래서 시큐리티 설정에 따로 만들어 뒀는데, 로그인이 안 된 경우 API 요청이면 401과 JSON을, 화면 요청이면 로그인 페이지로 리다이렉트합니다.
> 6장에서 401은 인증이 안 된 것, 403은 인증은 됐지만 권한이 없는 것이라고 했는데, 그 구분대로 나뉘어 있습니다.

**[2쪽 · 화면 코드]**
> 화면 쪽은 이 상태 코드를 보고 분기합니다. React의 fetch 래퍼는 401이면 로그인 페이지로 보내면서, 로그인 후 원래 페이지로 돌아오게 현재 주소를 같이 넘깁니다. 204면 본문이 없으니 null을 돌려주고요.
> 서버가 상태 코드를 정확히 줘야 화면이 이렇게 한 곳에서 처리할 수 있습니다.

**[2쪽 · 강의와 비교]**
> 마지막으로 강의와 다른 점 세 가지입니다.
> 강의에서는 201을 줄 때 `Location` 헤더로 새 리소스 주소를 알려 주라고 했는데, 실무는 바디에 id를 담아 줍니다.
> 401에 `WWW-Authenticate` 헤더도 보내지 않는데, 세션 기반 로그인 서비스에서는 보통 생략합니다.
> 그리고 상태 코드와 바디의 `code` 두 곳에 결과를 표시하고 있어서, 화면이 바디만 보게 되면 상태 코드의 의미가 약해질 수 있습니다. 이상입니다.

---

## 예상 질문과 답변

**Q1. 실무 A처럼 URI에 동사를 쓰면 안 되나요?**
> 동작은 합니다. 다만 같은 리소스에 URI가 여러 개 생기고(`getItemInfo`, `saveItem`, `deleteItem`), 메서드가 주는 정보(안전·멱등·캐시)를 못 씁니다. 강의도 메서드로 표현하기 애매한 작업에는 컨트롤 URI(동사)를 허용하니, "기본은 리소스 + 메서드, 예외만 동사"가 기준입니다.

**Q2. 등록과 수정을 `saveItem` 하나로 하면 무슨 문제가 있나요?**
> POST는 멱등이 아닙니다(4장 42쪽). 등록과 수정이 한 URI에 섞이면, 응답을 못 받아 재시도했을 때 수정이었는지 중복 등록이었는지 구분이 어렵습니다. 또 응답 코드를 201·200으로 나눌 수 없어 화면이 바디를 보고 판단해야 합니다.

**Q3. 수정에 PUT이 아니라 PATCH를 쓰는 이유는요?**
> PUT은 리소스를 통째로 바꿉니다(4장 26~32쪽). 보내지 않은 필드는 지워지는 게 원칙입니다. 화면에서 일부 항목만 고치는 경우가 대부분이라 PATCH가 맞습니다. 실제로 이 프로젝트도 PATCH 26곳, PUT 1곳입니다.

**Q4. 저장 버튼을 두 번 누르면요?**
> POST는 멱등이 아니라 두 건이 등록될 수 있습니다. 실무에서는 버튼 비활성화, 서버 쪽 중복 검사, 화면 이동이 있는 폼이면 PRG 패턴(6장)으로 막습니다.

**Q5. DELETE에 바디를 넣어도 되나요?**
> HTTP 명세상 DELETE 바디는 의미가 정해져 있지 않아서, 일부 프록시·클라이언트가 바디를 무시할 수 있습니다. 여러 건 삭제가 필요하면 `POST /api/admin/businessTrip/delete` 같은 컨트롤 URI나 쿼리 파라미터를 쓰는 방법도 있습니다. 이 프로젝트는 같은 서버 안에서만 쓰니 문제없이 동작하고 있습니다.

**Q6. 왜 `@RestControllerAdvice` 가 401·403을 못 잡나요?**
> 스프링 시큐리티는 서블릿 필터라서 요청이 컨트롤러(`DispatcherServlet` 이후)에 오기 전에 막습니다. `@RestControllerAdvice` 는 컨트롤러에서 던진 예외만 처리하므로, 필터 단계의 인증·인가 실패는 `AuthenticationEntryPoint`(401)와 `AccessDeniedHandler`(403)에서 따로 응답합니다.

**Q7. API 요청에 로그인 페이지 리다이렉트를 주면 안 되나요?**
> 화면(React·Ajax)이 302를 받으면 브라우저가 로그인 HTML을 따라가서, 화면 코드는 JSON 대신 HTML을 받게 됩니다. 그래서 API는 401 JSON을 주고, 이동은 화면이 401을 보고 직접 합니다.

**Q8. 상태 코드가 있는데 바디에 `code` 를 또 넣는 이유는요?**
> 예전 화면 코드가 바디의 `code` 로 성공·실패를 판단하던 흔적이 많습니다. 새 코드는 HTTP 상태 코드로 분기하고, 바디에는 메시지와 데이터만 두는 쪽이 강의 취지에 맞습니다.

**Q9. 500을 그대로 화면에 보여 줘도 되나요?**
> 메시지는 "서버 오류가 발생했습니다"처럼 일반 문구만 내리고, 자세한 내용(스택 트레이스)은 서버 로그(`log.error`)에만 남깁니다. 예외 내용을 그대로 내리면 내부 구조가 노출됩니다.

**Q10. 화면(뷰) 요청에서 예외가 나면요?**
> 화면용 `@ControllerAdvice` 가 따로 있어서 에러 페이지(500·403 화면)를 보여 줍니다. 다만 코드상 상태 코드를 따로 지정하지 않아, 에러 화면이 **200으로 나갈 수 있습니다**(실행 확인은 아직). 그러면 브라우저·모니터링 도구는 성공으로 봅니다. `@ResponseStatus` 를 붙여 500·403으로 내리는 게 강의 취지에 맞습니다.

---

## 발표 전 체크
- 실제 코드 사용 (폐업한 회사 프로젝트라 공개 가능 — 사용자 확인). 단, 계정·비밀번호·서버 주소 같은 값은 화면에 넣지 않기
- "같은 프로젝트에도 두 스타일이 공존한다"가 1쪽의 핵심 한 문장
- Q10(에러 화면 200)은 실행으로 확인하기 전까지 "가능성"으로만 말하기
