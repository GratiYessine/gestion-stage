package tn.iit.stages;

import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Finds the demo records used by the tests of the pages and of the API. The teacher is
 * Leïla Mansour, the student is Yessine Grati and the internship is theirs.
 */
public final class DemoRecords {

	private final JdbcTemplate jdbc;

	public DemoRecords(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	/**
	 * Replaces names such as {internship} with the identifiers of the demo records.
	 */
	public String fill(String text) {
		return text.replace("{internship}", id("internships where title = 'Portail de réservation en ligne'"))
			.replace("{student}", id("users where email = 'yessine.grati@etudiant.test'"))
			.replace("{teacher}", id("users where email = 'leila.mansour@iit.test'"))
			.replace("{company}", id("companies where name = 'Atelier Numérix'"))
			.replace("{step}",
					id("progress_steps where title = 'Développement' and completion_percent in (60, 100)"))
			.replace("{meeting}", id("meetings where agenda = 'Point sur le développement'"))
			.replace("{held}", id("meetings where agenda = 'Revue de la conception'"))
			.replace("{deliverable}", id("deliverables where title = 'Prototype'"));
	}

	public String id(String from) {
		return jdbc.queryForObject("select id from " + from, String.class);
	}

	public int count(String from) {
		return jdbc.queryForObject("select count(*) from " + from, Integer.class);
	}

}
