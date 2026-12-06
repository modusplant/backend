# 🪴ModusPlant
**DDD + Clean Architecture 기반으로 확장성을 높인 REST API 제공 커뮤니티 기반 식물 공유 플랫폼 서버**
### 진행 기간
* 2024.12 ~ 현재
### 핵심 가치
* **도메인 모듈화:** DDD + Clean Architecture 적용으로 핵심 비즈니스 로직의 일관성을 보장하고 잠재적 순환 의존 가능성 차단
* **데이터 무결성:** Bean Validation을 통한 초기 검증 + 도메인 모델에 검증 로직을 캡슐화 + 만약을 대비한 방어적 로직
* **성능 최적화:** Redis 캐싱을 통한 자주 접근하는 데이터 접근 오버헤드 절감 및 jOOQ를 통한 대규모 데이터 쿼리 성능 최적화

| 팀원  | 역할 |
| ------------- |:-------------:|
| 박준혁 | • Spring Security 인증/인가, 전역적 예외 핸들링<br>• 금지된 말 필터링, 일반 회원가입/댓글 API<br>• AWS 및 Vercel 배포/관리<br>• 회원 프로필/좋아요/신고/북마크/건의 및 버그 제보<br>• 게시글 최신순, 정확도순 검색 API |
| 송유정 | • 소셜 로그인(OAuth 2.0), JWT 생성 및 관리<br>• 비동기 푸시알림, 클라우드 스토리지 관리<br>• 게시글/게시글 1차+2차 카테고리/알림함 API |
| 고동혁 | • 이메일 서비스 연동, 로깅, 모니터링, CI/CD 파이프라인 구축<br>• Docker 컨테이너 기반 개발 및 프로덕션 환경 운영, 회원 약관 API |

<br>

## 📌 목차
- [주요 기능](#features)
- [아키텍처 설계](#architecture)
- [기술 스택](#tech-stack)
- [트러블슈팅](#troubleshooting)
- [API 명세서](#api)
- [협업 방식](#collaboration)
- [라이선스](#license)

<br>

<a id="features"></a>
# 📝 주요 기능
### 1. 인증 및 사용자 관리
* 회원가입(email/password), 소셜 로그인, 이메일 인증
* 사용자 프로필 관리, 비밀번호 재설정
* 소셜 계정 연동/해제, 회원 탈퇴

### 2. 커뮤니티 기능
* 게시글 및 댓글 작성/조회/수정/삭제
* 게시글 검색 및 대표사진 지정, 게시글 이미지 업로드
* 카테고리/최신순/좋아요/북마크에 따른 게시글 조회
* 게시글/작성자에 따른 댓글 조회
* 댓글 계층화 및 대댓글 작성, 커서 기반 댓글 페이지네이션
* 게시글 최신순/정확도순 검색, 식물명 검색, 회원별 검색 기록 관리
* 좋아요 및 북마크

### 3. 운영 및 피드백
* 게시글 및 댓글 신고
* 건의사항 및 버그 제보
* 금지어 필터링: 게시글/댓글/프로필 소개의 금지어 마스킹(`***`), 금지어가 포함된 닉네임 거부

<br>

<a id="architecture"></a>
# 🗺️ 아키텍처 설계

### 1. 설계 방향
* **경량의 domain 계층:** domain 계층은 상태 관리와 검증 로직만 포함하며, 비즈니스 흐름 제어 및 외부 API 오케스트레이션은 adapter 계층에서 처리
* **단순화한 usecase 계층:** 프로젝트 복잡도 고려 후 usecase는 인터페이스 중심으로 설계하고, 단일 메서드에 대응하는 과도한 클래스 생성을 지양
* **port & adapter 대응:** usecase 계층의 port는 domain 객체를 매개변수로 받고, framework 계층의 adapter가 이를 구현
* **프레임워크 격리:** Spring Data JPA, Redis 등 외부 의존성을 framework 계층으로 분리하여 domain 계층의 순수성 유지

### 2. 설계 도면(Diagram)

<img width="2648" height="1490" alt="소스 코드 아키텍처" src="https://github.com/user-attachments/assets/732455f1-39a1-40d6-b563-f0b613205395">

<details>
<summary> <strong>프로덕션 환경 아키텍처</strong> </summary>
<br />
<img width="5887" height="5210" alt="프로덕션 아키텍처" src="https://github.com/user-attachments/assets/43603f19-95bf-48e7-8c97-7c6ef3ad6eef" />
</details>

<details>
<summary> <strong>데이터 모델링</strong> </summary>
<br />
<img width="520" height="328" alt="게시글 테이블" src="https://github.com/user-attachments/assets/1c6a6d43-9662-44c3-a6c9-68fa268d1a87" />
<img width="517" height="175" alt="댓글 테이블" src="https://github.com/user-attachments/assets/44bee886-0dfa-401f-bc97-c630c1eb68c0" />
</details>

### 3. 패키지 레이아웃(Code Block)

```
📂 modusplant
  │ 📜 ModusplantApplication.java
  ├─📂 domains          # 📋 핵심 비즈니스 로직 및 도메인 모델
  │  ├─📂 account       # 계정 (Email, Identity, Social, Normal)
  │  ├─📂 comment       # 댓글
  │  └─ 📂 ...          # 회원, 알림, 게시글, 식물 기록, 검색, 약관
  ├─📂 infrastructure   # 🔨 공통의 관심사 및 인프라 (AOP, Config, JWT, Security, 금지어 필터링, 모니터링 등)
  └─📂 shared           # 🧺 전역 객체 Set (Constant, Exception, Kernel 등)
     └─📂 framework     # ✈️ 외부 SW 연동 (jOOQ, Spring Data JPA, Spring Data Redis 등)
```

<details>
<summary> <strong>도메인 내부 구조</strong> </summary>
<br />

- domain -> 외부 계층 의존 ❌  
- usecase -> domain 의존 ⭕  
- adapter -> usecase 의존 ⭕  
- framework -> adapter 의존 ⭕

```
📂 [domain_name]
 ├─📂 adapter   # Interface Adapter: 오케스트레이션 (Controller, Mapper, Helper, Event Listener, Translator)
 ├─📂 domain    # Business Logic: 핵심 비즈니스 로직 (Aggregate, Entity, VO, Domain Event)
 ├─📂 framework # Framework: 기술 구현체
 │  ├─📂 inbound   # REST Controller, 조건부 GET(ETag / Last-Modified) 평가
 │  └─📂 outbound  # JPA, jOOQ, Redis Repository, Scheduler
 └─📂 usecase   # Specification: 애플리케이션 사양 (Port, Request / Response, Read / Write Model)
```

</details>

<br>

<a id="tech-stack"></a>
# 🛠 기술 스택
### 1. 백엔드 & 영속성
* **Spring Boot 3.x & Java 21:** 알림 기능의 비동기 처리에 가상 스레드 도입
* **PostgreSQL 17:** GIN 인덱스로 비정형 데이터(JSONB) 검색 성능 개선
* **Hybrid 접근 방식**
    * JPA / Hibernate: 영속성 컨텍스트 기반 단순 DML 작업, dirty checking으로 데이터 무결성 확보
    * jOOQ: 영속성이 불필요한 대규모 READ, 복잡한 집계 쿼리 최적화
* **Flyway:** DB 스키마 변경 히스토리 관리 및 CI / CD 파이프라인과 결합하여 환경 간 스키마 동기화
* **Caffeine:** 식물명 검색에 쓰는 음역 식물명을 인메모리 캐시로 제공
* **ICU4J:** 유니코드 정규화와 정규화 뷰 기반 텍스트 정규화, 트라이(`CharsTrie`) 기반 금지된 말 탐지

### 2. 인프라 & 모니터링
* **Redis:** 캐싱을 통한 조회 성능 개선 및 토큰 blacklist 관리로 보안 강화
    * 댓글 경로의 멱등성(idempotency) 보장 및 순번 발급, 검색 기록, 최근 본 게시글 및 조회수 관리
* **LGTM Stack (Grafana, Loki, Prometheus, Tempo):** 소규모에 적합한 로그, 매트릭, 트레이싱 통합 관찰 환경 구축
    * OpenTelemetry Collector, Promtail, Alertmanager 연동, `trace_id`/`span_id`로 로그와 트레이스 연결
    * WARN/ERROR 로그가 발생한 트레이스를 효과적으로 보존하기 위한 tail sampling
* **Docker & GitHub Actions:** 테스트 → ARM64 이미지 빌드(GHCR) → 운영(EC2)/개발(Mac mini) 서버 배포
* **AWS SSM Parameter Store:** 배포 환경별 비밀 값 주입
* **Amazon S3:** presigned URL 기반 이미지/영상 업로드 및 조회
* **Spring AOP & Logback:** 코드 수준에서 로깅을 핵심 로직과 분리하여 중앙집중적으로 관리

### 3. 보안 & 품질
* **Spring Security & JWT:** Stateless 인증 구조로 서버 응답성 확보 및 DB 조회 비용 절감
* **JaCoCo:** 테스트 커버리지 기반 코드 품질 관리
* **MapStruct:** boilerplate 매핑 로직 제거, 매핑 과정 단순화

### 4. 외부 서비스
* **Mailjet:** 인증 코드로 사용자 이메일 정보의 신뢰성 확보
* **OAuth 2.0 (Google/Kakao):** 사용자 로그인 편의성 제공 및 가입 장벽 낮춤
    * Spring Security OAuth2 없이 인가 코드 흐름(authorization code flow)을 직접 구현, 소셜 로그인 세션도 일반 로그인과 같은 JWT로 발급
* **Firebase Cloud Messaging:** 푸시 알림 전송

<br>

<a id="troubleshooting"></a>
# 💡 트러블슈팅

### ⭐ DDD + Clean Architecture를 통해 인프라/프레임워크로부터 비즈니스 로직 분리
* **문제**: 기능이 확장됨에 따라 클래스 간 의존성 파악을 위한 불필요한 소통 발생, 불명확한 구조로 유지보수 어려움
* **의사 결정**: 비즈니스 로직 + 인프라/프레임워크 + 그 사이를 매개하는 계층으로 아키텍처 리팩토링
* **성과**: 도메인들 간 명확한 Boundary 설정, Jira 백로그 기준 신규 기능 개발 기간 약 30% 단축

<details>
<summary> <strong>Flyway로 DB 형상 관리</strong> </summary>

- **문제**: 수동 DDL 공유로 환경 간 스키마 불일치 발생, 변경 히스토리 추적 어려움
- **의사 결정**: Flyway 도입으로 실행 시 스키마 자동 마이그레이션
- **성과**: 환경 간 스키마 정합성 문제 및 스키마 불일치 문제 방지

</details>

<details>
<summary> <strong>JPA의 N+1 문제 근절 및 대용량 데이터 조회 최적화</strong> </summary>

- **문제**: 여러 테이블이 JOIN되는 대량의 데이터 조회 시 JPA의 N+1이 발생하여 성능 저하
- **해결**
    - 단순 CRUD는 JPA/Hibernate로 데이터 무결성 확보
    - 복잡한 통계와 Read 작업은 jOOQ로 Type-Safe하게 수행 및 성능 최적화
- **성과**: JPA의 N+1문제 근절 및 쿼리 가독성 개선

</details>

<details>
<summary> <strong>우회 표기된 금지어 탐지</strong> </summary>

- **문제**: 기호·공백·자모 분리로 우회한 금지어는 단순 문자열 비교로 매칭되지 않고, 반대로 `시발점` 같이 일반적인 단어는 오탐됨
- **의사 결정**
    - 원문에서 경량/공격적/음절/키 입력/줄 첫 글자 정규화 뷰 5종을 만들고, 뷰마다 ICU4J 트라이로 금지어를 탐색
    - 탐지 구간을 바탕으로 원문 구간의 문자열을 마스킹하고, 허용된 말과 토큰 경계 조건으로 일반 단어 오탐 억제
- **성과**: 우회 표기도 원래 단어로 탐지해 `***`로 마스킹, 허용된 말에 포함된 일반적인 단어는 그대로 유지

</details>

<details>
<summary> <strong>댓글 경로 중복 요청 및 순번 충돌 방지</strong> </summary>

- **문제**: 계층형 댓글의 경로(순번)를 동시에 또는 중복으로 요청하면 같은 경로가 중복 생성될 수 있음
- **의사 결정**
    - Redis setIfAbsent로 같은 요청을 한 번만 처리(멱등성 보장)
    - 다음 순번은 Redis increase로 서버에서 발급하되, 대응하는 Redis 키 값이 비어 있으면 DB로부터 최대 순번 로드
- **성과**: 중복 요청에 의한 댓글 중복 생성과 기존 요청과의 순번 충돌 방지

</details>

<details>
<summary> <strong>배포 실패 시 자동 롤백</strong> </summary>

- **문제**: 새 이미지의 컨테이너가 정상적으로 뜨지 않으면 서비스 중단으로 이어짐
- **의사 결정**: 기존 컨테이너를 `modusplant-be-previous`로 보존한 채 새 컨테이너를 띄우고, readiness 헬스 체크 결과에 따라 컨테이너 정상 교체 또는 복원
- **성과**: 실행 오류·`unhealthy`·재시작 발생 시 이전 컨테이너로 자동 복구

</details>

<br>

<a id="api"></a>
# 📕 API 명세서

### 설계 원칙
* 일관된 응답 구조: status, code, data
* 에러 코드 기반 클라이언트 처리 가능 구조
* 버전 관리되는 REST URI (/api/v1/...), 한 기능의 여러 버전은 엔드포인트별 `/v{n}/` 경로로 공존
* 관리자 전용 API는 `/api/admin/**` 경로로 분리하여 `ADMIN` 권한 검사
* 조건부 GET 요청(`If-None-Match` / `If-Modified-Since`)시 데이터에 변화가 없으면 본문 없이 304 응답

### API 명세서
[모두의식물 API 명세서](https://resonant-tortellini-b95.notion.site/API-f0f2e2fc4ece8308bc998140c1335d60)

### 댓글 추가 API 예시

<details>
<summary> 요청 </summary>

- postId: 댓글이 속한 게시글 식별자 (ULID)
- path: 계층형 댓글 구조를 표현하는 경로 값 (숫자.숫자.숫자...)
- content: 댓글 내용

```json
{
  "postId": "string",
  "path": "string",
  "content": "string"
}
```

</details>

<details>
<summary> 응답 </summary>

- status: HTTP 상태 코드
- code: 클라이언트 분기 처리를 위한 응답 코드
- message: 사용자 또는 디버깅을 위한 메시지

```json
{
  "status": 200,
  "code": "generic_success",
  "message": ""
}
```

```json
{
  "status": 400,
  "code": "empty_post_id",
  "message": "게시글의 식별자 값이 비었습니다"
}
```

</details>

<br>

<a id="collaboration"></a>
# 🖊️ 협업 방식

### 협업 구조 & 효과
* Jira 기반 과업(백로그) 관리 + Confluence 기반 문서 아카이빙
* Gitmoji 기반 커밋 메시지 형식 통일 -> 코드 변경 이력 파악 시간 감소
* PR 기반 코드 리뷰로 토의 문화 정착 -> 코드 품질 향상

### 브랜치 전략
* Jira 과업 단위로 브랜치 생성 (ex. MP-123)
* 작업 완료 후 PR -> 코드 리뷰 -> develop 병합
* develop 푸시 -> 개발 서버 배포, `v*` 태그 푸시 -> 운영 서버 배포 및 GitHub Release 생성

### 커밋 컨벤션

<details>
<summary>Gitmoji 목록</summary>

| 이모티콘 | 커밋 유형 | 의미 |
| --- | --- | --- |
| ✨ `:sparkles:` | `Feat` | 새로운 기능 추가 |
| 🐛 `:bug:` | `Fix` | 버그 해소 |
| 🚑 `:ambulance:` | `HOTFIX!` | 긴급 버그 해소 |
| 💄 `:lipstick:` | `Style` | CSS 및 UI 스타일 추가 및 수정 |
| ♻️ `:recycle:` | `Refactor` | 코드 리팩토링 |
| 🎨 `:art:` | `Format` | 코드 구조 / 서식 변경 (코드 자체 변경 없음) |
| 💥 `:boom:`  | `BREAKING!` | 거대한 변경 |
| 🔥 `:fire:` | `Remove` | 파일 삭제 |
| 🥅 `:goal_net:` | `Catch` | 잘못 작성된 코드 수정 |
| ➕ `:heavy_plus_sign:` | `Dependency` | 의존성 추가 |
| ➖ `:heavy_minus_sign:` | `Dependency` | 의존성 제거 |
| 📝 `:memo:` | `Docs` | 문서 추가 및 수정 |
| ⏪️ `:rewind:` | `Revert` | 변경 철회 |
| 💬 `:speech_balloon:` | `Comment` | 주석 추가 및 수정 |
| 🚚 `:truck:` | `Rename` | 파일 또는 폴더명 수정 및 이동 |
| ✅ `:white_check_mark:`  | `Test` | 테스트 코드 추가 및 수정 |
| 🔧 `:wrench:` | `Chore` | 잡다한 과업 |
| 🎉 `:tada:` | `Begin` | 프로젝트 시작 |

</details>

```
MP-289 :bug: Fix: 게시글 여러 번 수정 시 발생하는 낙관적 락 에러 해결

- 낙관적 락 충돌 문제를 방지하기 위해 전체 매핑 후 저장 방식을 제거하고 개별 필드 업데이트로 변경
- 엔티티 업데이트 메서드 추가
```

<br>

<a id="license"></a>
# ⚖️ 라이선스

이 프로젝트는 [PolyForm Noncommercial License 1.0.0](LICENSE)을 따릅니다.

* **허용 범위:** 개인 학습·연구·취미 등 비상업적 목적의 이용, 그리고 교육 기관·비영리 단체·공공 연구 기관·정부 기관의 이용
* **상업적 이용:** 저작권자의 사전 허가가 필요하며, [akdnjs0308@naver.com](mailto:akdnjs0308@naver.com)으로 문의
