package cloud.mingu.api.admin.service;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import cloud.mingu.api.error.ApiException;
import cloud.mingu.api.error.ErrorCode;

/** IP별 로그인 시도 횟수. 서버 메모리에만 있어서 서버를 다시 켜면 초기화된다. */
@Component
class LoginAttempts {

	private static final int MAX = 5;

	private static final Duration BLOCK = Duration.ofMinutes(15);

	private record Attempt(int count, Instant last) {
	}

	private final Map<String, Attempt> attempts = new HashMap<>();

	/**
	 * 비밀번호를 확인하기 전에 부른다. 동시에 여러 번 시도해도 5번을 넘지 못하도록,
	 * 실패한 다음이 아니라 시작할 때 센다.
	 */
	synchronized void start(String ip, Instant now) {
		attempts.values().removeIf(attempt -> !now.isBefore(attempt.last().plus(BLOCK)));

		Attempt previous = attempts.get(ip);
		if (previous != null && previous.count() >= MAX) {
			long seconds = Duration.between(now, previous.last().plus(BLOCK)).toSeconds() + 1;
			ApiException blocked = new ApiException(HttpStatus.TOO_MANY_REQUESTS, ErrorCode.TOO_MANY_REQUESTS);
			blocked.getHeaders().set(HttpHeaders.RETRY_AFTER, String.valueOf(seconds));
			throw blocked;
		}
		attempts.put(ip, new Attempt(previous == null ? 1 : previous.count() + 1, now));
	}

	/** 로그인에 성공하면 횟수를 초기화한다. */
	synchronized void clear(String ip) {
		attempts.remove(ip);
	}

}
