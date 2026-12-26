package cloud.mingu.api.note.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cloud.mingu.api.note.dto.NoteCategoryResponse;
import cloud.mingu.api.note.dto.NoteResponse;
import cloud.mingu.api.note.repository.NoteCategoryRepository;
import cloud.mingu.api.note.repository.NoteContentRepository;
import lombok.RequiredArgsConstructor;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class NoteService {

	private final NoteContentRepository contents;

	private final NoteCategoryRepository categories;

	public List<NoteResponse> findPublished() {
		return contents.findAllPublished().stream().map(NoteResponse::from).toList();
	}

	public List<NoteCategoryResponse> findPublishedCategories() {
		return categories.findAllPublished().stream().map(NoteCategoryResponse::from).toList();
	}

}
