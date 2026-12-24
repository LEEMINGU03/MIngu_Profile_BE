package cloud.mingu.api.error;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;

import lombok.Getter;

/** 정해진 code로 응답할 오류. */
@Getter
public class ApiException extends RuntimeException {

	private final HttpStatus status;

	private final ErrorCode code;

	private final HttpHeaders headers = new HttpHeaders();

	public ApiException(HttpStatus status, ErrorCode code) {
		super(code.name());
		this.status = status;
		this.code = code;
	}

}
