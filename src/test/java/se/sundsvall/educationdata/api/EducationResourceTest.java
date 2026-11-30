package se.sundsvall.educationdata.api;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;
import se.sundsvall.educationdata.Application;
import se.sundsvall.educationdata.api.model.Education;
import se.sundsvall.educationdata.api.model.EducationParameters;
import se.sundsvall.educationdata.api.model.PagedEducationResponse;
import se.sundsvall.educationdata.service.EducationService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;

@AutoConfigureWebTestClient
@SpringBootTest(classes = Application.class, webEnvironment = RANDOM_PORT)
@ActiveProfiles("junit")
class EducationResourceTest {

	private static final String EVENT_ID = "e.2281.123";
	private static final String LANGUAGE_OF_INSTRUCTIONS = "languageOfInstructions";
	private static final String LECTURE_TYPE = "lectureType";
	private static final String STUDY_LOCATION = "studyLocation";
	private static final String STUDY_PACE = "studyPace";
	private static final String CATEGORIES = "categories";
	private static final String DIRECTIONS = "directions";
	private static final String SCHOOL_TYPE = "schoolType";
	private static final String MUNICIPALITY_ID = "2281";

	@Autowired
	private WebTestClient webTestClient;

	@MockitoBean
	private EducationService educationService;

	@Test
	void search() {
		when(educationService.find(any(EducationParameters.class), isNull()))
			.thenReturn(PagedEducationResponse.builder()
				.withEducations(List.of(Education.builder().withId(EVENT_ID).build()))
				.build());

		final var response = webTestClient.get().uri("/2281/educations")
			.exchange()
			.expectStatus().isOk()
			.expectBody(PagedEducationResponse.class)
			.returnResult().getResponseBody();

		assertThat(response).isNotNull();
		assertThat(response.getEducations())
			.extracting(Education::getId)
			.containsExactly(EVENT_ID);
	}

	@Test
	void searchWithNoResult() {
		when(educationService.find(any(EducationParameters.class), isNull()))
			.thenReturn(PagedEducationResponse.builder()
				.withEducations(List.of())
				.build());

		final var response = webTestClient.get().uri("/2281/educations")
			.exchange()
			.expectStatus().isOk()
			.expectBody(PagedEducationResponse.class)
			.returnResult().getResponseBody();

		assertThat(response).isNotNull();
		assertThat(response.getEducations()).isEmpty();
	}

	@Test
	void searchKeepsCommaInProvider() {
		final var parameters = EducationParameters.builder()
			.withProvider(List.of("Folkuniversitetet, Sundsvall"))
			.build();

		webTestClient.get().uri("/2281/educations?provider={provider}", "Folkuniversitetet, Sundsvall")
			.exchange()
			.expectStatus().isOk();

		verify(educationService).find(parameters, null);
	}

	@Test
	void searchWithSeveralProviders() {
		final var parameters = EducationParameters.builder()
			.withProvider(List.of("Mittuniversitetet", "Testanordnare AB"))
			.build();

		webTestClient.get().uri("/2281/educations?provider={first}&provider={second}", "Mittuniversitetet", "Testanordnare AB")
			.exchange()
			.expectStatus().isOk();

		verify(educationService).find(parameters, null);
	}

	@Test
	void searchKeepsCommaInCategory() {
		final var parameters = EducationParameters.builder()
			.withCategories(List.of("Ekonomi, marknadsföring och administration"))
			.build();

		webTestClient.get().uri("/2281/educations?categories={category}", "Ekonomi, marknadsföring och administration")
			.exchange()
			.expectStatus().isOk();

		verify(educationService).find(parameters, null);
	}

	@Test
	void findEducationById() {
		final var education = Education.builder().withId(EVENT_ID).build();
		when(educationService.findEducationById(EVENT_ID, null)).thenReturn(education);

		final var response = webTestClient.get().uri("/2281/educations/{educationEventId}", EVENT_ID)
			.exchange()
			.expectStatus().isOk()
			.expectBody(Education.class)
			.returnResult().getResponseBody();

		assertThat(response).isNotNull();
		assertThat(response.getId()).isEqualTo(EVENT_ID);
	}

	@Test
	void findFilterValuesStudyLocation() {
		when(educationService.findFilterValues(STUDY_LOCATION, null)).thenReturn(List.of("Sundsvall", "Örnsköldsvik"));

		final var response = webTestClient.get().uri("/2281/educations/filters/{filterAttribute}/values", "studyLocation")
			.exchange()
			.expectStatus().isOk()
			.expectBody(String.class)
			.returnResult().getResponseBody();

		assertThat(response)
			.isNotNull()
			.contains("Sundsvall", "Örnsköldsvik");
	}

	@Test
	void findFilterValuesLectureType() {
		when(educationService.findFilterValues(LECTURE_TYPE, null)).thenReturn(List.of("Classroom", "Distance"));

		final var response = webTestClient.get().uri("/2281/educations/filters/{filterAttribute}/values", "lectureType")
			.exchange()
			.expectStatus().isOk()
			.expectBody(String.class)
			.returnResult().getResponseBody();

		assertThat(response)
			.isNotNull()
			.contains("Classroom", "Distance");
	}

	@Test
	void findFilterValuesStudyPace() {
		when(educationService.findFilterValues(STUDY_PACE, null)).thenReturn(List.of("100.0", "75.0", "50.0", "25.0"));

		final var response = webTestClient.get().uri("/2281/educations/filters/{filterAttribute}/values", "studyPace")
			.exchange()
			.expectStatus().isOk()
			.expectBody(String.class)
			.returnResult().getResponseBody();

		assertThat(response)
			.isNotNull()
			.contains("100.0", "75.0", "50.0", "25.0");
	}

	@Test
	void findFilterValuesLanguageOfInstructions() {
		when(educationService.findFilterValues(LANGUAGE_OF_INSTRUCTIONS, null)).thenReturn(List.of("swe", "eng"));

		final var response = webTestClient.get().uri("/2281/educations/filters/{filterAttribute}/values", "languageOfInstructions")
			.exchange()
			.expectStatus().isOk()
			.expectBody(String.class)
			.returnResult().getResponseBody();

		assertThat(response).isNotNull()
			.contains("swe", "eng");
	}

	@Test
	void findFilterValuesCategories() {
		when(educationService.findFilterValues(CATEGORIES, null)).thenReturn(List.of("transport", "teknik"));

		final var response = webTestClient.get().uri("/2281/educations/filters/{filterAttribute}/values", "categories")
			.exchange()
			.expectStatus().isOk()
			.expectBody(String.class)
			.returnResult().getResponseBody();

		assertThat(response).isNotNull()
			.contains("transport", "teknik");
	}

	@Test
	void findFilterValuesDirections() {
		when(educationService.findFilterValues(DIRECTIONS, null)).thenReturn(List.of("transportledare", "informations- och kommunikation"));

		final var response = webTestClient.get().uri("/2281/educations/filters/{filterAttribute}/values", "directions")
			.exchange()
			.expectStatus().isOk()
			.expectBody(String.class)
			.returnResult().getResponseBody();

		assertThat(response).isNotNull()
			.contains("transportledare", "informations- och kommunikation");
	}

	@Test
	void findFilterValuesSchoolType() {
		when(educationService.findFilterValues(SCHOOL_TYPE, null)).thenReturn(List.of("GY", "HS", "YH"));

		final var response = webTestClient.get().uri("/2281/educations/filters/{filterAttribute}/values", "schoolType")
			.exchange()
			.expectStatus().isOk()
			.expectBody(String.class)
			.returnResult().getResponseBody();

		assertThat(response).isNotNull()
			.contains("GY", "HS", "YH");
	}

	@Test
	void findFilterValuesProvider() {
		when(educationService.findFilterValues("provider", null)).thenReturn(List.of("Mittuniversitetet", "Testanordnare AB"));

		final var response = webTestClient.get().uri("/2281/educations/filters/{filterAttribute}/values", "provider")
			.exchange()
			.expectStatus().isOk()
			.expectBody(String.class)
			.returnResult().getResponseBody();

		assertThat(response).isNotNull()
			.contains("Mittuniversitetet", "Testanordnare AB");
	}

	@Test
	void findFilterValuesCredits() {
		when(educationService.findFilterValues("credits", null)).thenReturn(List.of("15.0", "100.0"));

		final var response = webTestClient.get().uri("/2281/educations/filters/{filterAttribute}/values", "credits")
			.exchange()
			.expectStatus().isOk()
			.expectBody(String.class)
			.returnResult().getResponseBody();

		assertThat(response).isNotNull()
			.contains("15.0", "100.0");
	}

}
