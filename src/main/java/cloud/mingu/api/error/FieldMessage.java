package cloud.mingu.api.error;

/** 오류 응답의 errors에 들어가는 항목별 이유. */
public record FieldMessage(String field, String message) {
}
