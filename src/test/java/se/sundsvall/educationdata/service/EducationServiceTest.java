package se.sundsvall.educationdata.service;

import java.time.LocalDate;
import java.time.Month;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import se.sundsvall.dept44.problem.Problem;
import se.sundsvall.educationdata.api.model.Education;
import se.sundsvall.educationdata.api.model.EducationParameters;
import se.sundsvall.educationdata.api.model.PagedEducationResponse;
import se.sundsvall.educationdata.integration.db.EducationEventEntityRepository;
import se.sundsvall.educationdata.integration.db.EducationInfoEntityRepository;
import se.sundsvall.educationdata.integration.db.EducationProviderEntityRepository;
import se.sundsvall.educationdata.integration.db.EventCategoryRepository;
import se.sundsvall.educationdata.integration.db.GyProgramCategoryRepository;
import se.sundsvall.educationdata.integration.db.ReferenceCategoryRepository;
import se.sundsvall.educationdata.integration.db.model.EducationEventEntity;
import se.sundsvall.educationdata.integration.db.model.EducationInfoEntity;
import se.sundsvall.educationdata.integration.db.model.EducationProviderEntity;
import se.sundsvall.educationdata.integration.db.model.GyProgramCategoryEntity;
import se.sundsvall.educationdata.integration.db.model.projection.CategoryProjection;
import se.sundsvall.educationdata.integration.db.model.projection.CreditsProjection;
import se.sundsvall.educationdata.integration.db.model.projection.DirectionProjection;
import se.sundsvall.educationdata.integration.db.model.projection.EventCategoryProjection;
import se.sundsvall.educationdata.integration.db.model.projection.LanguageOfInstructionsProjection;
import se.sundsvall.educationdata.integration.db.model.projection.LectureTypeProjection;
import se.sundsvall.educationdata.integration.db.model.projection.ProviderProjection;
import se.sundsvall.educationdata.integration.db.model.projection.SchoolTypeProjection;
import se.sundsvall.educationdata.integration.db.model.projection.StudyLocationProjection;
import se.sundsvall.educationdata.integration.db.model.projection.StudyPaceProjection;
import se.sundsvall.educationdata.service.mapper.EducationMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.http.HttpStatus.NOT_FOUND;

@ExtendWith(MockitoExtension.class)
class EducationServiceTest {

	@Mock
	private EducationEventEntityRepository educationEventEntityRepository;

	@Mock
	private EducationInfoEntityRepository educationInfoEntityRepository;

	@Mock
	private EducationProviderEntityRepository educationProviderEntityRepository;

	@Mock
	private ReferenceCategoryRepository referenceCategoryRepository;

	@Mock
	private GyProgramCategoryRepository gyProgramCategoryRepository;

	@Mock
	private EventCategoryRepository eventCategoryRepository;

	@Mock
	private EducationMapper educationMapper;

	@InjectMocks
	EducationService educationService;

	private static final String EVENT_ID = "e.2282.123";
	private static final String INFO_ID = "i.123";
	private static final String PROVIDER_ID = "p.123";
	private static final LocalDate LATEST_IMPORT_DATE = LocalDate.of(2026, Month.JUNE, 7);
	private static final EducationCategories EMPTY_LIST_OF_CATEGORIES = new EducationCategories(List.of(), List.of());

	@Test
	void findByEducationIdLatestImportWhenNullDate() {
		final var event = EducationEventEntity.builder().withEducationEventId(EVENT_ID).withEducationInfoId(INFO_ID).withEducationProviderId(PROVIDER_ID).withCreatedAt(LocalDate.of(2026, Month.JUNE, 7)).build();
		final var info = EducationInfoEntity.builder().withEducationInfoId(INFO_ID).build();
		final var provider = EducationProviderEntity.builder().withEducationProviderId(PROVIDER_ID).build();
		final var education = Education.builder().withId(EVENT_ID).build();

		when(educationEventEntityRepository.findLatestImportDate()).thenReturn(LATEST_IMPORT_DATE);
		when(educationEventEntityRepository.findByEducationEventIdAndCreatedAt(EVENT_ID, LATEST_IMPORT_DATE)).thenReturn(Optional.of(event));
		when(educationInfoEntityRepository.findByEducationInfoIdAndCreatedAt(INFO_ID, LATEST_IMPORT_DATE)).thenReturn(Optional.of(info));
		when(educationProviderEntityRepository.findByEducationProviderIdAndCreatedAt(PROVIDER_ID, LATEST_IMPORT_DATE)).thenReturn(Optional.of(provider));
		when(educationMapper.toEducation(event, info, provider, EMPTY_LIST_OF_CATEGORIES)).thenReturn(education);
		when(educationMapper.toCategories(any(), any())).thenReturn(EMPTY_LIST_OF_CATEGORIES);

		final var result = educationService.findEducationById(EVENT_ID, null);

		assertThat(result).isSameAs(education);
		verify(educationEventEntityRepository).findLatestImportDate();
	}

	@Test
	void findByEducationIdNotFoundThrows() {
		when(educationEventEntityRepository.findLatestImportDate()).thenReturn(LATEST_IMPORT_DATE);
		when(educationEventEntityRepository.findByEducationEventIdAndCreatedAt(EVENT_ID, LATEST_IMPORT_DATE)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> educationService.findEducationById(EVENT_ID, null))
			.isInstanceOf(Problem.class)
			.hasFieldOrPropertyWithValue("status", NOT_FOUND)
			.hasMessage("Not Found: Education with id 'e.2282.123' not found for import date '2026-06-07'");

		verifyNoInteractions(educationMapper, educationInfoEntityRepository, educationProviderEntityRepository);
	}

	@Test
	void findByEducationIdWithNoInfo() {
		final var event = EducationEventEntity.builder().withEducationEventId(EVENT_ID).withEducationInfoId(INFO_ID).withCreatedAt(LocalDate.of(2026, Month.JUNE, 7)).build();
		when(educationEventEntityRepository.findLatestImportDate()).thenReturn(LATEST_IMPORT_DATE);
		when(educationEventEntityRepository.findByEducationEventIdAndCreatedAt(EVENT_ID, LATEST_IMPORT_DATE)).thenReturn(Optional.of(event));
		when(educationInfoEntityRepository.findByEducationInfoIdAndCreatedAt(INFO_ID, LATEST_IMPORT_DATE)).thenReturn(Optional.empty());
		when(educationMapper.toCategories(any(), any())).thenReturn(EMPTY_LIST_OF_CATEGORIES);

		educationService.findEducationById(EVENT_ID, null);

		verify(educationMapper).toEducation(event, null, null, EMPTY_LIST_OF_CATEGORIES);
	}

	@Test
	void findEducationByIdUsesSpecificDate() {
		final var specificDate = LocalDate.of(2026, Month.JANUARY, 1);
		final var event = EducationEventEntity.builder().withEducationEventId(EVENT_ID).withEducationInfoId(INFO_ID).withCreatedAt(LocalDate.of(2026, Month.JANUARY, 1)).build();

		when(educationEventEntityRepository.findByEducationEventIdAndCreatedAt(EVENT_ID, specificDate))
			.thenReturn(Optional.of(event));
		when(educationInfoEntityRepository.findByEducationInfoIdAndCreatedAt(INFO_ID, specificDate))
			.thenReturn(Optional.empty());
		when(educationMapper.toCategories(any(), any())).thenReturn(EMPTY_LIST_OF_CATEGORIES);

		educationService.findEducationById(EVENT_ID, specificDate);

		verify(educationEventEntityRepository).findByEducationEventIdAndCreatedAt(EVENT_ID, specificDate);
		verify(educationEventEntityRepository, never()).findLatestImportDate();
		verify(educationInfoEntityRepository).findByEducationInfoIdAndCreatedAt(INFO_ID, specificDate);
		verify(educationMapper).toEducation(event, null, null, EMPTY_LIST_OF_CATEGORIES);
	}

	@Test
	void findWithInfo() {
		final var parameters = new EducationParameters();
		final var event = EducationEventEntity.builder().withEducationEventId(EVENT_ID).withEducationInfoId(INFO_ID).withEducationProviderId(PROVIDER_ID).withCreatedAt(LATEST_IMPORT_DATE).build();
		final var info = EducationInfoEntity.builder().withEducationInfoId(INFO_ID).build();
		final var provider = EducationProviderEntity.builder().withEducationProviderId(PROVIDER_ID).build();

		final var page = new PageImpl<>(List.of(event));

		when(educationEventEntityRepository.findLatestImportDate()).thenReturn(LATEST_IMPORT_DATE);
		when(educationMapper.toSort(any())).thenReturn(Sort.unsorted());
		when(educationMapper.toCategories(any(), any())).thenReturn(EMPTY_LIST_OF_CATEGORIES);
		when(educationEventEntityRepository.findAll(any(Specification.class), any(PageRequest.class))).thenReturn(page);
		when(educationInfoEntityRepository.findByEducationInfoIdInAndCreatedAt(Set.of(INFO_ID), LATEST_IMPORT_DATE))
			.thenReturn(List.of(EducationInfoEntity.builder().withEducationInfoId(INFO_ID).build()));
		when(educationProviderEntityRepository.findByEducationProviderIdInAndCreatedAt(Set.of(PROVIDER_ID), LATEST_IMPORT_DATE))
			.thenReturn(List.of(provider));
		when(educationMapper.toPagedEducationResponse(any(), any(), any(), any())).thenReturn(PagedEducationResponse.builder().build());

		educationService.find(parameters, null);

		verify(educationInfoEntityRepository).findByEducationInfoIdInAndCreatedAt(Set.of(INFO_ID), LATEST_IMPORT_DATE);
		verify(educationMapper).toPagedEducationResponse(page, Map.of(INFO_ID, info), Map.of(PROVIDER_ID, provider), Map.of(EVENT_ID, EMPTY_LIST_OF_CATEGORIES));
	}

	@Test
	void findWithSortByOnInfoField() {
		final var parameters = new EducationParameters();
		parameters.setSortBy(List.of("title"));
		final var page = new PageImpl<EducationEventEntity>(List.of());
		final var sort = Sort.by("educationInfo.title");

		when(educationEventEntityRepository.findLatestImportDate()).thenReturn(LATEST_IMPORT_DATE);
		when(educationMapper.toSort(parameters.sort())).thenReturn(sort);
		when(educationEventEntityRepository.findAll(any(Specification.class), any(PageRequest.class))).thenReturn(page);

		educationService.find(parameters, null);

		verify(educationEventEntityRepository).findAll(any(Specification.class), eq(PageRequest.of(0, parameters.getLimit(), sort)));
	}

	@Test
	void findFilterValuesForLectureType() {
		when(educationEventEntityRepository.findLatestImportDate()).thenReturn(LATEST_IMPORT_DATE);
		when(educationEventEntityRepository.findDistinctByCreatedAt(
			eq(LectureTypeProjection.class), eq(LATEST_IMPORT_DATE), any(Sort.class)))
			.thenReturn(List.of(() -> "distance"));

		assertThat(educationService.findFilterValues("lectureType", null))
			.containsExactly("distance");
	}

	@Test
	void findFilterValuesForLanguageOfInstructions() {
		when(educationEventEntityRepository.findLatestImportDate()).thenReturn(LATEST_IMPORT_DATE);
		when(educationEventEntityRepository.findDistinctByCreatedAt(
			eq(LanguageOfInstructionsProjection.class), eq(LATEST_IMPORT_DATE), any(Sort.class)))
			.thenReturn(List.of(() -> "swe"));

		assertThat(educationService.findFilterValues("languageOfInstructions", null))
			.containsExactly("swe");
	}

	@Test
	void findFilterValuesForCity() {
		when(educationEventEntityRepository.findLatestImportDate()).thenReturn(LATEST_IMPORT_DATE);
		when(educationEventEntityRepository.findDistinctByCreatedAt(
			eq(StudyLocationProjection.class), eq(LATEST_IMPORT_DATE), any(Sort.class)))
			.thenReturn(List.of(() -> "Sundsvall"));

		assertThat(educationService.findFilterValues("studyLocation", null))
			.containsExactly("Sundsvall");
	}

	@Test
	void findFilterValuesForStudyPace() {
		when(educationEventEntityRepository.findLatestImportDate()).thenReturn(LATEST_IMPORT_DATE);
		when(educationEventEntityRepository.findDistinctByCreatedAt(
			eq(StudyPaceProjection.class), eq(LATEST_IMPORT_DATE), any(Sort.class)))
			.thenReturn(List.of(() -> "75.0"));

		assertThat(educationService.findFilterValues("studyPace", null))
			.containsExactly("75.0");
	}

	@Test
	void findFilterValuesForCategories() {
		when(referenceCategoryRepository.findDistinctBy(eq(CategoryProjection.class), any(Sort.class)))
			.thenReturn(List.of(() -> "Teknik", () -> "Naturbruk", () -> null));
		when(gyProgramCategoryRepository.findAll())
			.thenReturn(List.of(
				GyProgramCategoryEntity.builder().withCategory("Bygg och anläggning").build(),
				GyProgramCategoryEntity.builder().withCategory("Naturbruk").build(),
				GyProgramCategoryEntity.builder().withCategory("").build()));

		assertThat(educationService.findFilterValues("categories", null))
			.containsExactlyInAnyOrder("Bygg och anläggning", "Naturbruk", "Teknik");
	}

	@Test
	void findFilterValuesForDirections() {
		when(referenceCategoryRepository.findDistinctBy(eq(DirectionProjection.class), any(Sort.class)))
			.thenReturn(List.of(() -> "Datateknik", () -> "Databaser"));

		assertThat(educationService.findFilterValues("directions", null))
			.containsExactlyInAnyOrder("Datateknik", "Databaser");
	}

	@Test
	void findFilterValuesForSchoolType() {
		when(educationEventEntityRepository.findLatestImportDate()).thenReturn(LATEST_IMPORT_DATE);
		when(educationInfoEntityRepository.findDistinctByCreatedAt(
			eq(SchoolTypeProjection.class), eq(LATEST_IMPORT_DATE), any(Sort.class)))
			.thenReturn(List.of(() -> "GY", () -> "HS"));

		assertThat(educationService.findFilterValues("schoolType", null))
			.containsExactly("GY", "HS");
	}

	@Test
	void findFilterValuesForProvider() {
		when(educationEventEntityRepository.findLatestImportDate()).thenReturn(LATEST_IMPORT_DATE);
		when(educationProviderEntityRepository.findDistinctByCreatedAt(
			eq(ProviderProjection.class), eq(LATEST_IMPORT_DATE), any(Sort.class)))
			.thenReturn(List.of(() -> "Mittuniversitetet", () -> "", () -> "Testanordnare AB"));

		assertThat(educationService.findFilterValues("provider", null))
			.containsExactly("Mittuniversitetet", "Testanordnare AB");
	}

	@Test
	void findFilterValuesForCredits() {
		when(educationEventEntityRepository.findLatestImportDate()).thenReturn(LATEST_IMPORT_DATE);
		when(educationInfoEntityRepository.findDistinctByCreatedAt(
			eq(CreditsProjection.class), eq(LATEST_IMPORT_DATE), any(Sort.class)))
			.thenReturn(List.of(() -> 7.5, () -> 15.0, () -> null, () -> 100.0));

		assertThat(educationService.findFilterValues("credits", null))
			.containsExactly("7.5", "15", "100");
	}

	@Test
	void findFilterValuesNonExistentCase() {
		when(educationEventEntityRepository.findLatestImportDate()).thenReturn(LATEST_IMPORT_DATE);
		assertThat(educationService.findFilterValues("nonsense", null)).isEmpty();
	}

	@Test
	void findAddsCategoriesAndDirections() {
		final var parameters = new EducationParameters();
		final var event = EducationEventEntity.builder().withEducationEventId("e.1").withEducationInfoId("i.1").withCreatedAt(LATEST_IMPORT_DATE).build();
		final var gyEvent = EducationEventEntity.builder().withEducationEventId("e.gy").withEducationInfoId("i.gy").withCreatedAt(LATEST_IMPORT_DATE).build();
		final var gyInfo = EducationInfoEntity.builder().withEducationInfoId("i.gy").withSchoolType("GY").withCode("BA25").build();
		final var page = new PageImpl<>(List.of(event, gyEvent));
		final var row1 = mock(EventCategoryProjection.class);
		final var row2 = mock(EventCategoryProjection.class);
		final var categories = new EducationCategories(List.of("Ekonomi", "Teknik"), List.of("El och energi", "Redovisning"));
		final var gyCategories = new EducationCategories(List.of("Bygg och anläggning"), List.of());

		when(row1.getEducationEventId()).thenReturn("e.1");
		when(row2.getEducationEventId()).thenReturn("e.1");
		when(educationEventEntityRepository.findLatestImportDate()).thenReturn(LATEST_IMPORT_DATE);
		when(educationMapper.toSort(any())).thenReturn(Sort.unsorted());
		when(educationEventEntityRepository.findAll(any(Specification.class), any(PageRequest.class))).thenReturn(page);
		when(educationInfoEntityRepository.findByEducationInfoIdInAndCreatedAt(Set.of("i.1", "i.gy"), LATEST_IMPORT_DATE)).thenReturn(List.of(gyInfo));
		when(eventCategoryRepository.findCategoriesByEducationEventIds(Set.of("e.1", "e.gy"))).thenReturn(List.of(row1, row2));
		when(gyProgramCategoryRepository.findAll()).thenReturn(List.of(
			GyProgramCategoryEntity.builder().withProgramCode("BA").withCategory("Bygg och anläggning").build()));
		when(educationMapper.toGyCategory(null, Map.of("BA", "Bygg och anläggning"))).thenReturn(null);
		when(educationMapper.toGyCategory(gyInfo, Map.of("BA", "Bygg och anläggning"))).thenReturn("Bygg och anläggning");
		when(educationMapper.toCategories(List.of(row1, row2), null)).thenReturn(categories);
		when(educationMapper.toCategories(List.of(), "Bygg och anläggning")).thenReturn(gyCategories);

		educationService.find(parameters, null);

		verify(educationMapper).toPagedEducationResponse(eq(page), any(), any(), eq(Map.of("e.1", categories, "e.gy", gyCategories)));
	}

}
