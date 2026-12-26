package cloud.mingu.api.profile.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import cloud.mingu.api.content.ContentVersion;
import cloud.mingu.api.profile.entity.ProfileContent;

public interface ProfileContentRepository extends JpaRepository<ProfileContent, ContentVersion> {
}
