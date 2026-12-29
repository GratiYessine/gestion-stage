package tn.iit.stages.dto;

import java.util.List;

public record TeacherDashboard(long students, long stepsToValidate, long lateSteps, List<AttentionItem> attention,
		List<MeetingDetails> upcomingMeetings, List<InternshipSummary> current) {
}
