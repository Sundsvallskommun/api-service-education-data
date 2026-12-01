package se.sundsvall.educationdata.api.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.util.List;
import java.util.Optional;
import se.sundsvall.educationdata.api.model.EducationParameters;

public class ValidSortByConstraintValidator implements ConstraintValidator<ValidSortBy, EducationParameters> {

	private static final String ERROR_MESSAGE_TEMPLATE = "given value %s is not valid, valid values are %s";

	@Override
	public boolean isValid(final EducationParameters parameters, final ConstraintValidatorContext context) {
		final var invalidValues = Optional.ofNullable(parameters).map(EducationParameters::getSortBy).orElse(List.of()).stream()
			.filter(sortBy -> SortField.fromValue(sortBy).isEmpty())
			.toList();
		final var valid = invalidValues.isEmpty();

		if (!valid) {
			useCustomMessageForValidation(context, ERROR_MESSAGE_TEMPLATE.formatted(String.join(", ", invalidValues), SortField.validValues()));
		}
		return valid;
	}

	private void useCustomMessageForValidation(final ConstraintValidatorContext constraintValidatorContext, final String message) {
		constraintValidatorContext.disableDefaultConstraintViolation();
		constraintValidatorContext.buildConstraintViolationWithTemplate(message).addConstraintViolation();
	}
}
