package se.sundsvall.educationdata.scheduler;

import java.time.LocalDate;
import java.time.ZoneId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import se.sundsvall.educationdata.service.EducationEventsService;
import se.sundsvall.educationdata.service.EducationInfosService;
import se.sundsvall.educationdata.service.EducationProvidersService;
import se.sundsvall.educationdata.service.PlannedEducationService;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;

@ExtendWith(MockitoExtension.class)
class SchedulerTest {

	@Mock
	private PlannedEducationService plannedEducationService;
	@Mock
	private EducationEventsService educationEventsService;
	@Mock
	private EducationInfosService educationInfosService;
	@Mock
	private EducationProvidersService educationProvidersService;

	private Scheduler scheduler;

	@BeforeEach
	void setUp() {
		scheduler = new Scheduler(educationEventsService, educationInfosService, educationProvidersService, plannedEducationService);
	}

	@Test
	void importSusaJsonTest() {
		scheduler.importSusaJson();

		verify(educationEventsService).saveAllPagesEventsJsonTable();
		verify(educationInfosService).saveAllPagesInfoJsonTable();
		verify(educationProvidersService).saveAllPagesProviderJsonTable();
		verifyNoMoreInteractions(educationEventsService, educationInfosService, educationProvidersService);
	}

	@Test
	void importPlannedEducationCategoriesTest() {
		scheduler.importPlannedEducationCategories();
		verify(plannedEducationService).importReferenceCategories();
		verifyNoInteractions(educationEventsService, educationInfosService, educationProvidersService);
	}

	@Test
	void createEntitiesFromJsonTest() {
		final var today = LocalDate.now(ZoneId.systemDefault());
		scheduler.createEntitiesFromJson();
		verify(educationEventsService).createEventEntitiesFromJson(today);
		verify(educationInfosService).createInfoEntitiesFromJson(today);
		verify(educationProvidersService).createProviderEntitiesFromJson(today);
		verifyNoMoreInteractions(educationEventsService, educationInfosService, educationProvidersService);
		verifyNoInteractions(plannedEducationService);
	}

	@Test
	void refreshCategoryRelations() {
		scheduler.refreshCategoryRelations();
		verify(plannedEducationService).refreshEventCategoryRelations();
		verifyNoMoreInteractions(plannedEducationService);
		verifyNoInteractions(educationEventsService, educationInfosService, educationProvidersService);
	}
}
