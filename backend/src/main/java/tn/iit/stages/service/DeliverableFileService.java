package tn.iit.stages.service;

import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.iit.stages.domain.Deliverable;
import tn.iit.stages.dto.FileDownload;
import tn.iit.stages.exception.ResourceNotFoundException;
import tn.iit.stages.repository.DeliverableRepository;

/**
 * Who can download the file of a deliverable: its student, the supervisor of the internship
 * and the administration. For anyone else, it is "not found".
 */
@Service
@Transactional(readOnly = true)
public class DeliverableFileService {

	private final DeliverableRepository deliverables;

	DeliverableFileService(DeliverableRepository deliverables) {
		this.deliverables = deliverables;
	}

	public FileDownload forStudent(Long studentId, Long deliverableId) {
		return download(deliverables.findByIdAndInternshipStudentId(deliverableId, studentId), deliverableId);
	}

	public FileDownload forSupervisor(Long teacherId, Long internshipId, Long deliverableId) {
		return download(deliverables.findByIdAndInternshipIdAndInternshipSupervisorId(deliverableId, internshipId,
				teacherId), deliverableId);
	}

	public FileDownload forAdministrator(Long internshipId, Long deliverableId) {
		return download(deliverables.findByIdAndInternshipId(deliverableId, internshipId), deliverableId);
	}

	private static FileDownload download(Optional<Deliverable> deliverable, Long id) {
		return deliverable.filter(found -> found.getFile() != null)
			.map(found -> new FileDownload(found.getFile().name(), found.getFile().format().getMediaType(),
					found.getContent().getBytes()))
			.orElseThrow(() -> new ResourceNotFoundException("File of deliverable " + id));
	}

}
