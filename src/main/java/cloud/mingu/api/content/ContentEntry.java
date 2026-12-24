package cloud.mingu.api.content;

/** 관리자 API의 항목. draft는 편집본, live는 공개본이다. 공개본이 없으면 live는 null이다. */
public record ContentEntry<T>(T draft, T live) {
}
