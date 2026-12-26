package cloud.mingu.api.profile.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import cloud.mingu.api.content.ContentEntry;
import cloud.mingu.api.content.ContentVersion;
import cloud.mingu.api.content.ImageUrl;
import cloud.mingu.api.error.ApiException;
import cloud.mingu.api.error.ErrorCode;
import cloud.mingu.api.error.FieldMessage;
import cloud.mingu.api.profile.dto.ProfileRequest;
import cloud.mingu.api.profile.dto.ProfileResponse;
import cloud.mingu.api.profile.entity.ProfileContent;
import cloud.mingu.api.profile.repository.ProfileContentRepository;
import lombok.RequiredArgsConstructor;

/** 관리자의 프로필 관리. 저장은 편집본만 바꾸고, 게시할 때 편집본을 공개본으로 복사한다. */
@Service
@Transactional
@RequiredArgsConstructor
public class ProfileAdminService {

	private static final int INTRO_MAX = 1000;

	private final ProfileContentRepository contents;

	@Transactional(readOnly = true)
	public ContentEntry<ProfileResponse> find() {
		return toEntry(findOrEmpty(ContentVersion.DRAFT));
	}

	public ContentEntry<ProfileResponse> saveDraft(ProfileRequest request) {
		ProfileRequest.Profile profile = request.profile();
		String intro = String.join("\n", profile.intro());
		if (intro.length() > INTRO_MAX) {
			throw new ApiException(HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_FAILED,
					List.of(new FieldMessage("profile.intro", "소개는 1,000자까지 쓸 수 있어요.")));
		}
		ProfileContent draft = findOrEmpty(ContentVersion.DRAFT);
		draft.update(profile.nameKo(), profile.nameEn(), profile.role(), profile.school(), intro, profile.interest(),
				profile.github(), profile.email(), profile.blogImage(), request.text());
		return toEntry(contents.save(draft));
	}

	public ContentEntry<ProfileResponse> publish() {
		ProfileContent draft = findOrEmpty(ContentVersion.DRAFT);
		checkPublishable(draft);

		ProfileContent live = findOrEmpty(ContentVersion.PUBLISHED);
		live.copyFrom(draft);
		contents.save(live);
		return toEntry(draft);
	}

	private void checkPublishable(ProfileContent draft) {
		List<FieldMessage> errors = new ArrayList<>();
		if (!StringUtils.hasText(draft.getNameKo())) {
			errors.add(new FieldMessage("profile.nameKo", "이름을 적으면 게시할 수 있어요."));
		}
		if (!ImageUrl.isPublishable(draft.getBlogImageUrl())) {
			errors.add(new FieldMessage("profile.blogImage", "사진은 https:// 주소나 avatar.png 같은 경로여야 해요."));
		}
		if (!errors.isEmpty()) {
			throw new ApiException(HttpStatus.CONFLICT, ErrorCode.NOT_PUBLISHABLE, errors);
		}
	}

	private ProfileContent findOrEmpty(ContentVersion version) {
		return contents.findById(version).orElseGet(() -> new ProfileContent(version));
	}

	private ContentEntry<ProfileResponse> toEntry(ProfileContent draft) {
		return new ContentEntry<>(ProfileResponse.from(draft),
				contents.findById(ContentVersion.PUBLISHED).map(ProfileResponse::from).orElse(null));
	}

}
