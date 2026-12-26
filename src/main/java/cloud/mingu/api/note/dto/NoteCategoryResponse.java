package cloud.mingu.api.note.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import cloud.mingu.api.note.entity.NoteCategory;

public record NoteCategoryResponse(String name, @JsonInclude(JsonInclude.Include.NON_EMPTY) String color) {

	public static NoteCategoryResponse from(NoteCategory category) {
		return new NoteCategoryResponse(category.getName(), category.getColor());
	}

}
