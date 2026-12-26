package cloud.mingu.api.profile.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cloud.mingu.api.content.ContentVersion;
import cloud.mingu.api.error.ApiException;
import cloud.mingu.api.error.ErrorCode;
import cloud.mingu.api.profile.dto.ProfileResponse;
import cloud.mingu.api.profile.repository.ProfileContentRepository;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ProfileService {

	private final ProfileContentRepository contents;

	/** 게시한 적이 없으면 404다. FE는 고정 데이터를 보여 준다. */
	@Transactional(readOnly = true)
	public ProfileResponse findPublished() {
		return contents.findById(ContentVersion.PUBLISHED)
			.map(ProfileResponse::from)
			.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND));
	}

}
