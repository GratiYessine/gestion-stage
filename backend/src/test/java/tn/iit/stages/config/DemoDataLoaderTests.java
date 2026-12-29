package tn.iit.stages.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.transaction.annotation.Transactional;
import tn.iit.stages.DemoApplicationTest;
import tn.iit.stages.domain.Deliverable;
import tn.iit.stages.repository.DeliverableRepository;

@DemoApplicationTest
@Transactional
class DemoDataLoaderTests {

	@Autowired
	private DeliverableRepository deliverables;

	@Test
	void everyDemoDeliverableHasItsFile() throws IOException {
		List<Deliverable> loaded = deliverables.findAll();

		assertThat(loaded).extracting(deliverable -> deliverable.getFile().name())
			.containsExactlyInAnyOrder("cahier-des-charges.pdf", "dossier-de-conception.pdf",
					"retours-demonstration.xlsx", "conception-suivi-livraisons.pdf", "description-des-donnees.xlsx");
		for (Deliverable deliverable : loaded) {
			assertThat(deliverable.getContent().getBytes())
				.isEqualTo(new ClassPathResource("db/demo/files/" + deliverable.getFile().name()).getContentAsByteArray());
		}
	}

}
