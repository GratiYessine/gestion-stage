package tn.iit.stages.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.iit.stages.domain.Internship;
import tn.iit.stages.domain.InternshipStatus;
import tn.iit.stages.domain.MeetingStatus;
import tn.iit.stages.dto.AdminDashboard;
import tn.iit.stages.dto.AttentionItem;
import tn.iit.stages.dto.AttentionKind;
import tn.iit.stages.dto.InternshipSummary;
import tn.iit.stages.dto.LabelCount;
import tn.iit.stages.dto.MeetingDetails;
import tn.iit.stages.dto.PasswordRequest;
import tn.iit.stages.dto.TeacherDashboard;
import tn.iit.stages.repository.InternshipRepository;
import tn.iit.stages.repository.InternshipSpecifications;
import tn.iit.stages.repository.MeetingRepository;
import tn.iit.stages.repository.UserRepository;

@Service
@Transactional(readOnly = true)
public class DashboardService {

	private final InternshipRepository internships;

	private final MeetingRepository meetings;

	private final UserRepository users;

	private final InternshipMapper mapper;

	private final Clock clock;

	DashboardService(InternshipRepository internships, MeetingRepository meetings, UserRepository users,
			InternshipMapper mapper, Clock clock) {
		this.internships = internships;
		this.meetings = meetings;
		this.users = users;
		this.mapper = mapper;
		this.clock = clock;
	}

	public AdminDashboard forAdministrator() {
		List<Internship> all = internships.findAll(Specification.unrestricted(), InternshipService.NEWEST_FIRST);
		List<AttentionItem> attention = all.stream()
			.flatMap(mapper::attention)
			.filter(item -> item.kind() != AttentionKind.STEP_TO_VALIDATE)
			.sorted(Comparator.comparing(AttentionItem::kind))
			.toList();
		return new AdminDashboard(countStatus(all, InternshipStatus.IN_PROGRESS),
				countStatus(all, InternshipStatus.PLANNED), countKind(attention, AttentionKind.NO_SUPERVISOR),
				countKind(attention, AttentionKind.LATE_STEP), all.size(), byStatus(all), byProgram(all), attention,
				inProgress(all), passwordRequests());
	}

	public TeacherDashboard forTeacher(Long teacherId) {
		List<Internship> supervised = internships.findAll(InternshipSpecifications.supervisedBy(teacherId),
				InternshipService.NEWEST_FIRST);
		List<AttentionItem> attention = supervised.stream()
			.flatMap(mapper::attention)
			.sorted(Comparator.comparing(AttentionItem::kind).reversed())
			.toList();
		return new TeacherDashboard(currentCount(supervised), countKind(attention, AttentionKind.STEP_TO_VALIDATE),
				countKind(attention, AttentionKind.LATE_STEP), attention, upcomingMeetings(teacherId),
				inProgress(supervised));
	}

	public List<MeetingDetails> meetingsOf(Long teacherId) {
		return meetings.findByInternshipSupervisorIdOrderByScheduledAt(teacherId)
			.stream()
			.map(mapper::toDetails)
			.toList()
			.reversed();
	}

	private List<MeetingDetails> upcomingMeetings(Long teacherId) {
		LocalDateTime now = LocalDateTime.now(clock);
		return meetings.findByInternshipSupervisorIdOrderByScheduledAt(teacherId)
			.stream()
			.filter(meeting -> meeting.getStatus() == MeetingStatus.PLANNED && meeting.getScheduledAt().isAfter(now))
			.map(mapper::toDetails)
			.toList();
	}

	private List<PasswordRequest> passwordRequests() {
		return users.findByEnabledTrueAndPasswordRequestedAtNotNullOrderByPasswordRequestedAt()
			.stream()
			.map(user -> new PasswordRequest(user.getId(), InternshipMapper.fullName(user), user.getEmail(), user.role(),
					LocalDateTime.ofInstant(user.getPasswordRequestedAt(), clock.getZone())))
			.toList();
	}

	private List<InternshipSummary> inProgress(List<Internship> internships) {
		return internships.stream()
			.filter(internship -> internship.getStatus() == InternshipStatus.IN_PROGRESS)
			.map(mapper::toSummary)
			.toList();
	}

	private static List<LabelCount> byStatus(List<Internship> internships) {
		return Arrays.stream(InternshipStatus.values())
			.map(status -> new LabelCount(status.name(), countStatus(internships, status)))
			.toList();
	}

	private static List<LabelCount> byProgram(List<Internship> internships) {
		Map<String, Long> counts = internships.stream()
			.collect(Collectors.groupingBy(internship -> internship.getStudent().getProgram(), Collectors.counting()));
		return counts.entrySet()
			.stream()
			.map(entry -> new LabelCount(entry.getKey(), entry.getValue()))
			.sorted(Comparator.comparingLong(LabelCount::count).reversed().thenComparing(LabelCount::label))
			.toList();
	}

	private static long currentCount(List<Internship> internships) {
		return countStatus(internships, InternshipStatus.PLANNED)
				+ countStatus(internships, InternshipStatus.IN_PROGRESS);
	}

	private static long countStatus(List<Internship> internships, InternshipStatus status) {
		return internships.stream().filter(internship -> internship.getStatus() == status).count();
	}

	private static long countKind(List<AttentionItem> items, AttentionKind kind) {
		return items.stream().filter(item -> item.kind() == kind).count();
	}

}
