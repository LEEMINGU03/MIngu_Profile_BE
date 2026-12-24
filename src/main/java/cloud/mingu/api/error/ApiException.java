package cloud.mingu.api.error;

import java.util.List;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;

import lombok.Getter;

/** 정해진 code로 응답할 오류. */
@Getter
public class ApiException extends RuntimeException {

	private final HttpStatus status;

	private final ErrorCode code;

	/** 항목별 이유. 없으면 비어 있다. */
	private final List<FieldMessage> errors;

	private final HttpHeaders headers = new HttpHeaders();

	public ApiException(HttpStatus status, ErrorCode code) {
		this(status, code, List.of());
	}

	public ApiException(HttpStatus status, ErrorCode code, List<FieldMessage> errors) {
		super(code.name());
		this.status = status;
		this.code = code;
		this.errors = errors;
	}

}
