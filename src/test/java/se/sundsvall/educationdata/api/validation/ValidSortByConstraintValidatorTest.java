package se.sundsvall.educationdata.api.validation;

import jakarta.validation.ConstraintValidatorContext;
import java.util.List;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import se.sundsvall.educationdata.api.model.EducationParameters;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ValidSortByConstraintValidatorTest {

	@Mock
	private ConstraintValidatorContext constraintValidatorContextMock;

	@Mock
	private ConstraintValidatorContext.ConstraintViolationBuilder constraintViolationBuilderMock;

	@InjectMocks
	private ValidSortByConstraintValidator validator;

	@ParameterizedTest
	@ValueSource(strings = {
		"educationEventId", "title", "eventTitle", "code", "credits", "schoolType", "studyLocation", "studyPace", "startDate", "endDate", "applicationDateStart", "applicationDateEnd"
	})
	void validSortByTest(final String sortBy) {
		final var parameters = EducationParameters.builder().build();
		parameters.setSortBy(List.of(sortBy));

		assertThat(validator.isValid(parameters, constraintValidatorContextMock)).isTrue();
	}

	@ParameterizedTest
	@ValueSource(strings = {
		"invalid", "city", "coursePostUrl", ""
	})
	void invalidSortByTest(final String sortBy) {
		final var parameters = EducationParameters.builder().build();
		parameters.setSortBy(List.of(sortBy));
		when(constraintValidatorContextMock.buildConstraintViolationWithTemplate(any())).thenReturn(constraintViolationBuilderMock);

		assertThat(validator.isValid(parameters, constraintValidatorContextMock)).isFalse();

		verify(constraintValidatorContextMock).disableDefaultConstraintViolation();
		verify(constraintValidatorContextMock).buildConstraintViolationWithTemplate("given value %s is not valid, valid values are %s".formatted(sortBy, SortField.validValues()));
		verify(constraintViolationBuilderMock).addConstraintViolation();
	}
}
