package se.sundsvall.educationdata.service;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.apache.commons.lang3.StringUtils;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import se.sundsvall.dept44.problem.Problem;
import se.sundsvall.educationdata.api.model.Education;
import se.sundsvall.educationdata.api.model.EducationParameters;
import se.sundsvall.educationdata.api.model.PagedEducationResponse;
import se.sundsvall.educationdata.api.validation.SortField;
import se.sundsvall.educationdata.integration.db.EducationEventEntityRepository;
import se.sundsvall.educationdata.integration.db.EducationInfoEntityRepository;
import se.sundsvall.educationdata.integration.db.EducationProviderEntityRepository;
import se.sundsvall.educationdata.integration.db.EventCategoryRepository;
import se.sundsvall.educationdata.integration.db.GyProgramCategoryRepository;
import se.sundsvall.educationdata.integration.db.ReferenceCategoryRepository;
import se.sundsvall.educationdata.integration.db.model.EducationEventEntity;
import se.sundsvall.educationdata.integration.db.model.EducationInfoEntity;
import se.sundsvall.educationdata.integration.db.model.EducationInfoEntity_;
import se.sundsvall.educationdata.integration.db.model.EducationProviderEntity;
import se.sundsvall.educationdata.integration.db.model.GyProgramCategoryEntity;
import se.sundsvall.educationdata.integration.db.model.projection.CategoryProjection;
import se.sundsvall.educationdata.integration.db.model.projection.DirectionProjection;
import se.sundsvall.educationdata.integration.db.model.projection.EventCategoryProjection;
import se.sundsvall.educationdata.integration.db.model.projection.LanguageOfInstructionsProjection;
import se.sundsvall.educationdata.integration.db.model.projection.LectureTypeProjection;
import se.sundsvall.educationdata.integration.db.model.projection.SchoolTypeProjection;
import se.sundsvall.educationdata.integration.db.model.projection.StudyLocationProjection;
import se.sundsvall.educationdata.integration.db.model.projection.StudyPaceProjection;
import se.sundsvall.educationdata.integration.db.specification.EducationSpecification;
import se.sundsvall.educationdata.service.mapper.EducationMapper;

import static java.util.function.UnaryOperator.identity;
import static java.util.stream.Collectors.toMap;
import static org.springframework.http.HttpStatus.NOT_FOUND;
import static se.sundsvall.educationdata.integration.db.model.EducationEventEntity_.CITY;
import static se.sundsvall.educationdata.integration.db.model.EducationEventEntity_.LANGUAGE_OF_INSTRUCTIONS;
import static se.sundsvall.educationdata.integration.db.model.EducationEventEntity_.LECTURE_TYPE;
import static se.sundsvall.educationdata.integration.db.model.EducationEventEntity_.STUDY_PACE;
import static se.sundsvall.educationdata.integration.db.model.EducationInfoEntity_.SCHOOL_TYPE;
import static se.sundsvall.educationdata.integration.db.model.ReferenceCategoryEntity_.CATEGORY_NAME;
import static se.sundsvall.educationdata.integration.db.model.ReferenceCategoryEntity_.DIRECTION_NAME;

@Service
public class EducationService {

	private final EducationEventEntityRepository educationEventEntityRepository;
	private final EducationInfoEntityRepository educationInfoEntityRepository;
	private final EducationProviderEntityRepository educationProviderEntityRepository;
	private final ReferenceCategoryRepository referenceCategoryRepository;
	private final GyProgramCategoryRepository gyProgramCategoryRepository;
	private final EventCategoryRepository eventCategoryRepository;
	private final EducationMapper educationMapper;

	private static final String EDUCATION_NOT_FOUND = "Education with id '%s' not found for import date '%s'";
	private static final String STUDY_LOCATION = "studyLocation";

	public EducationService(EducationEventEntityRepository educationEventEntityRepository, EducationInfoEntityRepository educationInfoEntityRepository, EducationProviderEntityRepository educationProviderEntityRepository,
		ReferenceCategoryRepository referenceCategoryRepository, GyProgramCategoryRepository gyProgramCategoryRepository, EventCategoryRepository eventCategoryRepository,
		EducationMapper educationMapper) {
		this.educationEventEntityRepository = educationEventEntityRepository;
		this.educationInfoEntityRepository = educationInfoEntityRepository;
		this.educationProviderEntityRepository = educationProviderEntityRepository;
		this.referenceCategoryRepository = referenceCategoryRepository;
		this.gyProgramCategoryRepository = gyProgramCategoryRepository;
		this.eventCategoryRepository = eventCategoryRepository;
		this.educationMapper = educationMapper;
	}

	public Education findEducationById(String educationEventId, LocalDate date) {
		final var importDate = defaultLatestDateIfNull(date);
		final var event = educationEventEntityRepository.findByEducationEventIdAndCreatedAt(educationEventId, importDate)
			.orElseThrow(() -> Problem.valueOf(NOT_FOUND, EDUCATION_NOT_FOUND.formatted(educationEventId, importDate)));
		final var info = Optional.ofNullable(event.getEducationInfoId())
			.flatMap(infoId -> educationInfoEntityRepository.findByEducationInfoIdAndCreatedAt(infoId, event.getCreatedAt())).orElse(null);
		final var provider = Optional.ofNullable(event.getEducationProviderId())
			.flatMap(providerId -> educationProviderEntityRepository.findByEducationProviderIdAndCreatedAt(providerId, event.getCreatedAt())).orElse(null);
		final var infosById = Optional.ofNullable(info).map(found -> Map.of(found.getEducationInfoId(), found)).orElse(Map.of());
		final var categories = getCategories(List.of(event), infosById).get(educationEventId);
		return educationMapper.toEducation(event, info, provider, categories);
	}

	public PagedEducationResponse find(EducationParameters parameters, LocalDate date) {
		date = defaultLatestDateIfNull(date);
		final var pageable = PageRequest.of(parameters.getPage() - 1, parameters.getLimit(), toSort(parameters.sort()));
		final var specification = EducationSpecification.createSpecification(parameters, date);
		final var result = educationEventEntityRepository.findAll(specification, pageable);
		final var infosById = getInfos(result.getContent(), date);
		return educationMapper.toPagedEducationResponse(result, infosById, getProviders(result.getContent(), date), getCategories(result.getContent(), infosById));
	}

	private Map<String, EducationInfoEntity> getInfos(final List<EducationEventEntity> events, LocalDate date) {
		final var infoIds = events.stream().map(EducationEventEntity::getEducationInfoId).filter(Objects::nonNull).collect(Collectors.toSet());
		return educationInfoEntityRepository.findByEducationInfoIdInAndCreatedAt(infoIds, date).stream()
			.collect(toMap(EducationInfoEntity::getEducationInfoId, identity()));
	}

	private Map<String, EducationProviderEntity> getProviders(final List<EducationEventEntity> events, final LocalDate date) {
		final var providerIds = events.stream().map(EducationEventEntity::getEducationProviderId).filter(Objects::nonNull).collect(Collectors.toSet());
		return educationProviderEntityRepository.findByEducationProviderIdInAndCreatedAt(providerIds, date).stream()
			.collect(toMap(EducationProviderEntity::getEducationProviderId, identity()));
	}

	public List<String> findFilterValues(final String attribute, LocalDate date) {
		date = defaultLatestDateIfNull(date);
		return switch (attribute) {

			case LECTURE_TYPE -> educationEventEntityRepository.findDistinctByCreatedAt(LectureTypeProjection.class, date, Sort.by(LECTURE_TYPE)).stream()
				.filter(Objects::nonNull)
				.map(LectureTypeProjection::getLectureType)
				.toList();
			case LANGUAGE_OF_INSTRUCTIONS -> educationEventEntityRepository.findDistinctByCreatedAt(LanguageOfInstructionsProjection.class, date, Sort.by(LANGUAGE_OF_INSTRUCTIONS)).stream()
				.filter(Objects::nonNull)
				.map(LanguageOfInstructionsProjection::getLanguageOfInstructions)
				.toList();
			case STUDY_LOCATION -> educationEventEntityRepository.findDistinctByCreatedAt(StudyLocationProjection.class, date, Sort.by(CITY)).stream()
				.filter(Objects::nonNull)
				.map(StudyLocationProjection::getCity)
				.toList();
			case STUDY_PACE -> educationEventEntityRepository.findDistinctByCreatedAt(StudyPaceProjection.class, date, Sort.by(STUDY_PACE)).stream()
				.filter(Objects::nonNull)
				.map(StudyPaceProjection::getStudyPace)
				.toList();
			case SCHOOL_TYPE -> educationInfoEntityRepository.findDistinctByCreatedAt(SchoolTypeProjection.class, date, Sort.by(EducationInfoEntity_.SCHOOL_TYPE)).stream()
				.filter(Objects::nonNull)
				.map(SchoolTypeProjection::getSchoolType)
				.filter(StringUtils::isNotEmpty)
				.toList();
			case "categories" -> Stream.concat(referenceCategoryRepository.findDistinctBy(CategoryProjection.class, Sort.by(CATEGORY_NAME)).stream()
				.filter(Objects::nonNull)
				.map(CategoryProjection::getCategoryName),
				gyProgramCategoryRepository.findAll().stream()
					.map(GyProgramCategoryEntity::getCategory))
				.filter(StringUtils::isNotEmpty)
				.distinct()
				.sorted()
				.toList();
			case "directions" -> referenceCategoryRepository.findDistinctBy(DirectionProjection.class, Sort.by(DIRECTION_NAME)).stream()
				.filter(Objects::nonNull)
				.map(DirectionProjection::getDirectionName)
				.toList();
			default -> List.of();
		};
	}

	private Map<String, EducationCategories> getCategories(final List<EducationEventEntity> events, final Map<String, EducationInfoEntity> infosById) {
		if (events.isEmpty()) {
			return Map.of();
		}
		final var eventIds = events.stream().map(EducationEventEntity::getEducationEventId).collect(Collectors.toSet());
		final var rowsByEventId = eventCategoryRepository.findCategoriesByEducationEventIds(eventIds).stream()
			.collect(Collectors.groupingBy(EventCategoryProjection::getEducationEventId));
		final var gyCategoryByProgramCode = gyProgramCategoryRepository.findAll().stream()
			.filter(gy -> gy.getProgramCode() != null && gy.getCategory() != null)
			.collect(toMap(GyProgramCategoryEntity::getProgramCode, GyProgramCategoryEntity::getCategory));

		return events.stream()
			.collect(toMap(EducationEventEntity::getEducationEventId, event -> toCategories(
				rowsByEventId.getOrDefault(event.getEducationEventId(), List.of()),
				toGyCategory(Optional.ofNullable(event.getEducationInfoId()).map(infosById::get).orElse(null), gyCategoryByProgramCode))));
	}

	private static EducationCategories toCategories(final List<EventCategoryProjection> rows, final String gyCategory) {
		final var categories = Stream.concat(rows.stream().map(EventCategoryProjection::getCategoryName), Stream.ofNullable(gyCategory))
			.filter(Objects::nonNull)
			.distinct()
			.sorted()
			.toList();
		final var directions = rows.stream()
			.map(EventCategoryProjection::getDirectionName)
			.filter(Objects::nonNull)
			.distinct()
			.sorted()
			.toList();
		return new EducationCategories(categories, directions);
	}

	private static String toGyCategory(final EducationInfoEntity info, final Map<String, String> gyCategoryByProgramCode) {
		if (info == null || !"GY".equals(info.getSchoolType()) || info.getCode() == null || info.getCode().length() < 2) {
			return null;
		}
		return gyCategoryByProgramCode.get(info.getCode().substring(0, 2));
	}

	private static Sort toSort(final Sort requested) {
		return Sort.by(requested.stream()
			.map(order -> order.withProperty(SortField.fromValue(order.getProperty())
				.map(SortField::getProperty)
				.orElse(order.getProperty())))
			.toList());
	}

	private LocalDate defaultLatestDateIfNull(LocalDate date) {
		return Optional.ofNullable(date).orElseGet(educationEventEntityRepository::findLatestImportDate);
	}
}
