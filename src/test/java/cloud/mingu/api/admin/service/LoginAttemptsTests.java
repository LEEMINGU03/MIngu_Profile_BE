package cloud.mingu.api.admin.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import java.time.Duration;
import java.time.Instant;

import org.junit.jupiter.api.Test;

import cloud.mingu.api.error.ApiException;

class LoginAttemptsTests {

	private static final String IP = "203.0.113.1";

	private final LoginAttempts attempts = new LoginAttempts();

	private final Instant now = Instant.parse("2026-12-24T00:00:00Z");

	@Test
	void 다섯_번_시도하면_15분_동안_막고_남은_시간을_알려_준다() {
		tryFiveTimes();

		assertThat(retryAfter(now)).isEqualTo("901");
		assertThat(retryAfter(now.plus(Duration.ofMinutes(14)))).isEqualTo("61");
		assertThatCode(() -> attempts.start(IP, now.plus(Duration.ofMinutes(15)))).doesNotThrowAnyException();
	}

	@Test
	void 막힌_동안_계속_시도해도_막히는_시간이_늘지_않는다() {
		tryFiveTimes();
		retryAfter(now.plus(Duration.ofMinutes(10)));

		assertThatCode(() -> attempts.start(IP, now.plus(Duration.ofMinutes(15)))).doesNotThrowAnyException();
	}

	@Test
	void 성공하면_횟수를_처음부터_센다() {
		tryFiveTimes();
		attempts.clear(IP);

		assertThatCode(this::tryFiveTimes).doesNotThrowAnyException();
	}

	@Test
	void 다른_IP는_막지_않는다() {
		tryFiveTimes();

		assertThatCode(() -> attempts.start("203.0.113.2", now)).doesNotThrowAnyException();
	}

	private void tryFiveTimes() {
		for (int i = 0; i < 5; i++) {
			attempts.start(IP, now);
		}
	}

	private String retryAfter(Instant at) {
		ApiException blocked = catchThrowableOfType(ApiException.class, () -> attempts.start(IP, at));
		return blocked.getHeaders().getFirst("Retry-After");
	}

}
