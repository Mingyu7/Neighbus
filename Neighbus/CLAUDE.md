# NEIGHBUS (네이버스)

동네 이웃끼리 **동아리(club)** 를 만들고, 동아리 안에서 **오프라인 모임(recruitment)** 을 여는 지역 커뮤니티 웹 서비스.
KDT 파이널 팀 프로젝트. 2025-11 ~ 2025-12, 4명(김정학, 이민규, 서재민, 김기현).

## 실행

1. 로컬 MySQL에 `neighbus` DB를 만들고 `테이블 생성.txt`를 실행한다(테이블 + 등급/지역/카테고리 기초 데이터).
2. `src/main/resources/application.properties`를 채운다. **이 파일은 git에 없다. 지우면 복구할 수 없다.**
   필요한 키: DB 비밀번호, `spring.ai.openai.api-key`, `cloud.aws.credentials.*`, `cloud.aws.s3.bucket`,
   `cloud.aws.region.static`, `coolsms.api.key/secret`, `weather.api.key`(OpenWeatherMap),
   `google.maps.appkey`, `kakao.javascript.appkey`, Google OAuth client-id/secret, `spring.mail.*`(Gmail SMTP)
3. `./gradlew bootRun`으로 띄우고 http://localhost:8090 에 접속한다. `TomcatConfig`가 8080 HTTP 커넥터도 하나 더 연다.
   `keystore.p12`는 있지만 지금 properties에 `server.ssl.*` 설정이 없어서 HTTPS는 꺼져 있다(배포할 때 쓰던 것으로 추정).
4. 관리자 계정은 `ADMIN_SETUP.md`를 본다. 비밀번호 해시는 `./gradlew encodePassword`(`util/PasswordEncoderUtil`)로 만든다.
   관리자 자동 생성 클래스 `AdminAccountInitializer`는 `@Component`가 주석 처리돼 있어서 동작하지 않는다.

테스트는 컨텍스트 로드 테스트 1개(`src/test/.../www/NeighbusApplicationTests.java`)뿐이다. 변경 사항은 브라우저에서 직접 확인한다.

## 기술 스택

| 영역 | 사용 기술 |
|---|---|
| 백엔드 | Spring Boot 3.5.8, Java 17, Gradle |
| DB | MySQL + MyBatis 3.0.3(XML 매퍼, `map-underscore-to-camel-case=true`) |
| 화면 | Thymeleaf(SSR) + thymeleaf-extras-springsecurity6, Bootstrap 5, 바닐라 JS/jQuery, 채팅 일부는 Vue |
| 인증 | Spring Security 세션(폼 로그인 + Google OAuth2). 모바일(`/api/mobile/**`)만 **JWT** |
| 실시간 | Spring WebSocket + STOMP + SockJS |
| 파일 | AWS S3(SDK v2, `s3/S3UploadService`) |
| 외부 API | OpenAI(Spring AI 1.1.0, 챗봇), OpenWeatherMap(날씨), Google Maps / Kakao Maps(모임 위치), CoolSMS/Nurigo(문자 인증), Gmail SMTP(이메일 인증) |
| 스케줄 | `Scheduler.java`의 `@Scheduled` |

## 폴더 구조

```
Neighbus/                     ← git 루트
└─ Neighbus/                  ← Gradle 프로젝트 루트(이 파일 위치)
   ├─ build.gradle
   ├─ 테이블 생성.txt          ← DDL 전체 + 기초 데이터(DB 스키마의 기준 문서)
   ├─ NEIGHBUS_PROJECT_DOCS.txt, ARCHITECTURE_SPECIFICATION.txt  ← 기능 명세(날짜는 틀림, git log가 정확)
   └─ src/main
      ├─ java/com/neighbus/
      │  ├─ NeighbusApplication.java
      │  ├─ SecurityConfig.java, JwtTokenProvider.java, JwtAuthenticationFilter.java
      │  ├─ Scheduler.java, Util.java
      │  ├─ config/        OAuth2UserService, 로그인 성공/실패 핸들러, WebSocketConfig, TomcatConfig
      │  ├─ account/       회원가입, 로그인, 아이디/비밀번호 찾기(이메일·SMS)
      │  ├─ club/          동아리(+ GlobalControllerAdvice: 모든 페이지에 공통 모델 추가)
      │  ├─ recruitment/   동아리 안의 모임
      │  ├─ chat/          STOMP 채팅(ChatController), 방 관리(RoomController)
      │  ├─ alarm/         알림
      │  ├─ friend/        친구(UUID 코드)
      │  ├─ gallery/, freeboard/   사진 갤러리, 자유게시판(댓글·대댓글, 좋아요/싫어요)
      │  ├─ notice/, inquiry/      공지, 1:1 문의
      │  ├─ admin/         관리자 대시보드, 신고, 회원 정지
      │  ├─ mypage/, main/, about/, weather/, chatbot/
      │  ├─ s3/            S3Config, S3UploadService
      │  └─ util/          FileService, PagingDTO, PasswordEncoderUtil
      └─ resources/
         ├─ application.properties(git 미포함), keystore.p12, prompt.txt(챗봇 시스템 프롬프트)
         ├─ templates/<기능>/*.html, templates/fragments|include(공통 네비바·푸터)
         └─ static/css|js|sys_img
```

### 계층 패턴(모든 기능 패키지가 같은 구조)

```
XxxController           → Thymeleaf 뷰를 반환(페이지)
XxxRestController       → 웹용 JSON API(AJAX, 대부분 /api/...)
XxxMobileRestController → 모바일용 JSON API(/api/mobile/..., JWT)
XxxService(+Impl)       → 비즈니스 로직(Impl 없이 Service만 있는 패키지도 있음)
XxxMapper.java + *.xml  → MyBatis. XML은 같은 java 패키지에 있음
XxxDTO                  → DB 행이자 화면 데이터(엔티티 계층 없음)
```

- **매퍼 XML이 `src/main/java`에 있다.** `build.gradle`의 `processResources`가 `**/*.xml`을 리소스로 복사하고,
  `mybatis.mapper-locations=classpath:com/neighbus/**/*.xml`이 그 파일을 찾는다. 새 XML도 Mapper.java 옆에 둔다.
- XML 파일 이름 규칙이 제각각이다(`mapper_account.xml`, `club_mapper.xml`, `ChatMapper.xml` 등). `namespace`는 반드시 Mapper의 전체 클래스 이름이어야 한다.
- 로그는 대부분 `System.out.println`으로 찍는다.

## DB 테이블(전체 정의는 `테이블 생성.txt`)

| 분류 | 테이블 |
|---|---|
| 회원 | `users`, `grades`(0 관리자 / 1 비인증 / 2 인증 / 3 신뢰), `provinces`, `cities`(지역) |
| 동아리 | `club_categorys`, `clubs`, `club_members` |
| 모임 | `recruitments`, `recruitment_member` |
| 채팅 | `chat_room`, `chat_message` |
| 친구 | `friend_state`(요청), `friends`(확정) |
| 게시판 | `freeboards`, `freeboard_images`, `freeboard_comments`, `freeboard_reactions`. `galleries`/`gallery_*`도 같은 구성 |
| 고객지원 | `notices`, `inquiry_category`, `inquiries`, `inquiry_comments` |
| 기타 | `notification`, `reports`, `visit_history` |

## 핵심 동작 흐름

### 1. 로그인
- 웹 폼: `/account/login` 페이지 → POST `/loginProc` → Spring Security → `CustomAuthenticationSuccessHandler`
  (등급 0이면 `/admin`, 나머지는 `/`로 이동). 세션 유지 14일.
- Google: `oauth2Login` → `CustomOAuth2UserService.loadUser`(회원 조회, 없으면 생성) → 같은 성공 핸들러.
- 모바일: `/api/mobile/account/mobileLogin`에서 JWT 발급 → 이후 요청은 `JwtAuthenticationFilter`가 인증.
- 로그인 사용자 객체(principal)는 `AccountDTO`다(UserDetails와 OAuth2User를 둘 다 구현). 컨트롤러는 보통 이 객체로 현재 사용자를 가져온다.
- 접근 허용·권한 규칙과 CSRF 예외(`/api/**` 경로)는 모두 `SecurityConfig.filterChain`에 있다.

### 2. 동아리 → 모임 → 채팅방
1. 동아리 생성(`club/`): 만든 사람이 모임장이 된다.
2. 모임 생성: `RecruitmentServiceImpl.createRecruitment`
   → `recruitments` INSERT → **roomId = 모임 id인 `chat_room`을 자동으로 만든다**(`linkedRecruitmentId`).
3. 참여: `joinRecruitment`가 중복 참여 확인 → `maxUser` 확인(선착순) → `recruitment_member` INSERT 순서로 처리한다.
4. `Scheduler.closeExpiredRecruitments`가 1분마다 시간이 지난 모임을 `CLOSED`로 바꾼다.
   `unblockUser`는 매일 0시에 정지 기간이 끝난 회원을 풀어준다.
5. 동아리 캘린더는 모임이 있는 날짜를 강조 표시한다(`getMeetingDatesByClubId`).

### 3. 실시간 채팅(WebSocket / STOMP)
- 엔드포인트 `/ws-stomp`(SockJS). 보낼 때는 `/pub/chat/message`, 받을 때는 `/sub/chat/room/{roomId}`를 구독한다.
- `ChatController.message`: 닉네임 조회 → `chat_message` 저장 → 방 전체에 전송 → 알림 발송.
  - `recipientUsername`이 있으면 **친구 1:1 채팅**이다(roomId = `"{작은id}_{큰id}"`, `FriendController`에서 만든다).
  - 없으면 **모임 단체 채팅**이다(roomId = 모임 id). 보낸 사람을 뺀 모든 참여자에게 알림이 간다.

### 4. 알림
- `NotificationService.send(receiverId, type, content, url)`:
  `notification` INSERT → `convertAndSendToUser(receiverId, "/queue/notifications")`로 실시간 전송.
- 클라이언트는 `/user/queue/notifications`를 구독한다. 네비바 배지 숫자는 `GlobalControllerAdvice`가 모든 페이지에 넣는 `unreadCount` 값이다.
- 알림이 생기는 경우: 채팅 메시지, 친구 요청 등. 알림을 누르면 저장된 `url`로 이동한다.

### 5. 이미지 업로드
- `S3UploadService.upload(key, file)`가 `https://{bucket}.s3.amazonaws.com/{key}`를 돌려준다. DB에는 이 URL만 저장한다.
- 프로필 사진, 동아리 대표 이미지, 갤러리·자유게시판 글에서 쓴다(여러 장이면 `*_images` 테이블에 저장).

### 6. 기타
- 친구: 상대방의 `users` UUID 코드로 요청한다(자기 자신 추가와 중복 요청은 막혀 있다).
- 챗봇: `/chatbot/*` → `ChatService`(Spring AI ChatClient + `prompt.txt`). 동기 응답 버전과 스트리밍 버전이 있다.
- 날씨: `WeatherService`가 OpenWeatherMap을 호출한다(도시 이름 또는 위도/경도). 결과는 동아리 페이지에 표시된다.
- 신고: `static/js/report.js` → `ReportApiController` → `reports` 테이블 → 관리자 페이지에서 처리.

## 주의할 점
- `application.properties`는 git에 없다. 1년이 지났으니 모든 키의 만료 여부를 확인한다.
- `keystore.p12`가 git에 올라가 있다. 저장소가 공개라면 이 인증서는 노출된 것으로 본다.
- `application.properties`의 한글 주석이 인코딩 문제로 깨져 있다(실행에는 영향 없음).
- 모임 마감 스케줄러가 **1분마다** 돈다(테스트용 설정이 남은 것).
- `withdrawalRecruitment`에 TODO가 있다: 모임장이 탈퇴하지 못하게 막는 로직이 아직 없다.
