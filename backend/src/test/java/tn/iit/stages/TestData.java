package tn.iit.stages;

import java.time.LocalDate;
import tn.iit.stages.domain.Company;
import tn.iit.stages.domain.Internship;
import tn.iit.stages.domain.Student;
import tn.iit.stages.domain.Teacher;

/**
 * Fictional entities for tests. The key keeps unique columns distinct.
 */
public final class TestData {

	public static final LocalDate START = LocalDate.of(2027, 2, 1);

	private TestData() {
	}

	public static Student student(String key) {
		return new Student("Prénom", "Étudiant", key + "@etudiant.test", "hash", "N-" + key, "Génie logiciel");
	}

	public static Teacher teacher(String key) {
		return new Teacher("Prénom", "Enseignant", key + "@enseignant.test", "hash", "Informatique");
	}

	public static Company company() {
		return new Company("Société Exemple", "Logiciel", null, null, null, null);
	}

	public static Internship internship(Student student, Company company) {
		return new Internship(student, company, "Stage de test", null, START, START.plusMonths(4));
	}

}
