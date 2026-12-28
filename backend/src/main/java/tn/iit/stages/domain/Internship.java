package tn.iit.stages.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * An internship and its follow-up. Steps, meetings, observations and deliverables are
 * created through the internship and are deleted with it.
 */
@Entity
@Table(name = "internships")
public class Internship {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "student_id")
	private Student student;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "company_id")
	private Company company;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "supervisor_id")
	private Teacher supervisor;

	@Column(nullable = false)
	private String title;

	private String description;

	@Column(nullable = false)
	private LocalDate startDate;

	@Column(nullable = false)
	private LocalDate endDate;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private InternshipStatus status = InternshipStatus.PLANNED;

	@OneToMany(mappedBy = "internship", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("position")
	private List<ProgressStep> steps = new ArrayList<>();

	@OneToMany(mappedBy = "internship", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("scheduledAt")
	private List<Meeting> meetings = new ArrayList<>();

	@OneToMany(mappedBy = "internship", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("createdAt")
	private List<Observation> observations = new ArrayList<>();

	@OneToMany(mappedBy = "internship", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("submittedAt")
	private List<Deliverable> deliverables = new ArrayList<>();

	protected Internship() {
	}

	public Internship(Student student, Company company, String title, String description, LocalDate startDate,
			LocalDate endDate) {
		if (!endDate.isAfter(startDate)) {
			throw new IllegalArgumentException("The end date must be after the start date");
		}
		this.student = Objects.requireNonNull(student);
		this.company = Objects.requireNonNull(company);
		this.title = title;
		this.description = description;
		this.startDate = startDate;
		this.endDate = endDate;
	}

	public void assignSupervisor(Teacher teacher) {
		this.supervisor = Objects.requireNonNull(teacher);
	}

	/**
	 * Average completion of the steps, rounded down so that 100 means every step is done.
	 */
	public int progressPercent() {
		return (int) steps.stream().mapToInt(ProgressStep::getCompletionPercent).average().orElse(0);
	}

	public ProgressStep addStep(int position, String title, LocalDate dueDate) {
		ProgressStep step = new ProgressStep(this, position, title, dueDate);
		steps.add(step);
		return step;
	}

	public Meeting addMeeting(LocalDateTime scheduledAt, String location, String agenda) {
		Meeting meeting = new Meeting(this, scheduledAt, location, agenda);
		meetings.add(meeting);
		return meeting;
	}

	public Observation addObservation(Teacher author, ObservationType type, String content, Instant createdAt) {
		Observation observation = new Observation(this, author, type, content, createdAt);
		observations.add(observation);
		return observation;
	}

	public Deliverable addDeliverable(String title, String description, String url, Instant submittedAt) {
		Deliverable deliverable = new Deliverable(this, title, description, url, submittedAt);
		deliverables.add(deliverable);
		return deliverable;
	}

	public Long getId() {
		return id;
	}

	public Student getStudent() {
		return student;
	}

	public Company getCompany() {
		return company;
	}

	public Teacher getSupervisor() {
		return supervisor;
	}

	public String getTitle() {
		return title;
	}

	public String getDescription() {
		return description;
	}

	public LocalDate getStartDate() {
		return startDate;
	}

	public LocalDate getEndDate() {
		return endDate;
	}

	public InternshipStatus getStatus() {
		return status;
	}

	public List<ProgressStep> getSteps() {
		return Collections.unmodifiableList(steps);
	}

	public List<Meeting> getMeetings() {
		return Collections.unmodifiableList(meetings);
	}

	public List<Observation> getObservations() {
		return Collections.unmodifiableList(observations);
	}

	public List<Deliverable> getDeliverables() {
		return Collections.unmodifiableList(deliverables);
	}

}
