# Ssucon Webflux 애플리케이션

이 프로젝트는 AI 통합 채팅 서비스를 시연하는 Spring Webflux 애플리케이션입니다.

## 주요 기능

*   실시간 채팅 기능
*   다중 AI 서비스 (Gemini, OpenAI) 통합
*   Spring Webflux를 사용한 반응형 프로그래밍

## 사용 기술

*   Java 17
*   Spring Boot 3
*   Spring Webflux
*   Gradle
*   Project Reactor
*   Google Gemini API
*   OpenAI API

## 시작하기

### 전제 조건

*   Java Development Kit (JDK) 17 이상
*   Gradle (선택 사항, 래퍼 포함)

### 설치

1.  저장소 복제:

    ```bash
    git clone https://github.com/your-username/ssucon-webflux.git
    cd ssucon-webflux
    ```

2.  프로젝트 빌드:

    ```bash
    ./gradlew build
    ```

### 애플리케이션 실행

애플리케이션을 실행하려면 다음 명령을 실행하십시오:

```bash
./gradlew bootRun
```

애플리케이션은 `http://localhost:8080`에서 시작됩니다.

## API 엔드포인트

*   `POST /chat/send`: 채팅 메시지를 보내고 AI 응답을 받습니다.

## 패키지 구조

이 프로젝트는 클린 아키텍처 원칙에서 영감을 받은 계층형 아키텍처를 따릅니다:

*   `application`: 애플리케이션 서비스 및 입출력 포트를 포함합니다.
*   `domain`: 핵심 비즈니스 로직, 엔티티 및 도메인 서비스를 포함합니다.
*   `infrastructure`: 외부 인터페이스 (어댑터) 구현 및 인프라 구성을 포함합니다.
*   `presentation`: API 계층을 위한 REST 컨트롤러 및 DTO를 포함합니다.

## 기여

기여를 환영합니다! 언제든지 풀 리퀘스트를 제출해 주세요.

## 라이선스

이 프로젝트는 MIT 라이선스에 따라 라이선스가 부여됩니다.