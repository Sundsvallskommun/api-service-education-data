package se.sundsvall.educationdata.integration.db;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;

import java.util.List;
import java.util.Set;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import se.sundsvall.educationdata.integration.db.model.EventCategoryEntity;
import se.sundsvall.educationdata.integration.db.model.projection.EventCategoryProjection;

@CircuitBreaker(name = "eventCategoryRepository")
public interface EventCategoryRepository extends JpaRepository<EventCategoryEntity, String> {
	@Modifying
	@Query("""
		DELETE FROM EventCategoryEntity e
		WHERE e.educationEventId IN (SELECT s.educationEventId FROM EventCategoryStagingEntity s)
		""")
	void deleteEventRelationsForStagedEventIds();

	@Modifying
	@Query("""
		INSERT INTO EventCategoryEntity (id, educationEventId, directionId)
		SELECT s.id, s.educationEventId, s.directionId
		FROM EventCategoryStagingEntity s
		""")
	void saveStagedToEventCategory();

	@Query("""
		SELECT e.educationEventId AS educationEventId, r.categoryName AS categoryName, r.directionName AS directionName
		FROM EventCategoryEntity e
		JOIN ReferenceCategoryEntity r ON r.directionId = e.directionId
		WHERE e.educationEventId IN :educationEventIds
		""")
	List<EventCategoryProjection> findCategoriesByEducationEventIds(@Param("educationEventIds") Set<String> educationEventIds);
}
