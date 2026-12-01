package se.sundsvall.educationdata.api.validation;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import se.sundsvall.educationdata.integration.db.model.EducationEventEntity_;
import se.sundsvall.educationdata.integration.db.model.EducationInfoEntity_;

public enum SortField {
	EDUCATION_EVENT_ID("educationEventId", EducationEventEntity_.EDUCATION_EVENT_ID),
	TITLE("title", EducationEventEntity_.EDUCATION_INFO + "." + EducationInfoEntity_.TITLE),
	EVENT_TITLE("eventTitle", EducationEventEntity_.TITLE),
	CODE("code", EducationEventEntity_.EDUCATION_INFO + "." + EducationInfoEntity_.CODE),
	CREDITS("credits", EducationEventEntity_.EDUCATION_INFO + "." + EducationInfoEntity_.CREDITS),
	SCHOOL_TYPE("schoolType", EducationEventEntity_.EDUCATION_INFO + "." + EducationInfoEntity_.SCHOOL_TYPE),
	STUDY_LOCATION("studyLocation", EducationEventEntity_.CITY),
	STUDY_PACE("studyPace", EducationEventEntity_.STUDY_PACE),
	START_DATE("startDate", EducationEventEntity_.START_DATE),
	END_DATE("endDate", EducationEventEntity_.END_DATE),
	APPLICATION_DATE_START("applicationDateStart", EducationEventEntity_.APPLICATION_DATE_START),
	APPLICATION_DATE_END("applicationDateEnd", EducationEventEntity_.APPLICATION_DATE_END);

	private final String value;
	private final String property;

	SortField(final String value, final String property) {
		this.value = value;
		this.property = property;
	}

	public String getValue() {
		return value;
	}

	public String getProperty() {
		return property;
	}

	public static Optional<SortField> fromValue(final String value) {
		return Arrays.stream(values())
			.filter(field -> field.value.equals(value))
			.findFirst();
	}

	public static List<String> validValues() {
		return Arrays.stream(values())
			.map(SortField::getValue)
			.toList();
	}
}
