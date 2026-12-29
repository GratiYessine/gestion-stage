package tn.iit.stages.web.api;

import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

final class Created {

	private Created() {
	}

	/**
	 * Answers 201 with the address of the new record, which is the address of the list
	 * followed by the identifier. Without the host, it stays right behind a proxy.
	 */
	static ResponseEntity<Void> at(Long id) {
		String path = ServletUriComponentsBuilder.fromCurrentRequestUri().path("/{id}").buildAndExpand(id).getPath();
		return ResponseEntity.created(URI.create(path)).build();
	}

}
