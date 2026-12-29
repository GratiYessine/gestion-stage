package tn.iit.stages.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import tn.iit.stages.TestFiles;

class FileFormatTests {

	static Stream<Arguments> accepted() {
		return Stream.of(Arguments.of("rapport.pdf", TestFiles.PDF, FileFormat.PDF),
				Arguments.of("RAPPORT.V2.PDF", TestFiles.PDF, FileFormat.PDF),
				Arguments.of("suivi.xlsx", TestFiles.XLSX, FileFormat.XLSX),
				Arguments.of("suivi.xls", TestFiles.XLS, FileFormat.XLS));
	}

	@ParameterizedTest
	@MethodSource("accepted")
	void pdfAndExcelAreRecognized(String name, byte[] content, FileFormat expected) {
		assertThat(FileFormat.of(name, content)).contains(expected);
	}

	static Stream<Arguments> refused() {
		return Stream.of(Arguments.of("page.html", "<html></html>".getBytes()),
				Arguments.of("programme.pdf", new byte[] { 'M', 'Z', 0, 0 }),
				Arguments.of("page.pdf", "<html>%PDF-1.7</html>".getBytes()),
				Arguments.of("rapport.exe", TestFiles.PDF), Arguments.of("rapport.pdf.exe", TestFiles.PDF),
				Arguments.of("rapport.xlsx", TestFiles.PDF), Arguments.of("suivi.pdf", TestFiles.XLSX),
				Arguments.of("lettre.xlsx", TestFiles.DOCX), Arguments.of("lettre.xls", TestFiles.DOC),
				Arguments.of("rapport", TestFiles.PDF), Arguments.of("pdf.", TestFiles.PDF),
				Arguments.of("", TestFiles.PDF), Arguments.of("vide.pdf", new byte[0]));
	}

	@ParameterizedTest
	@MethodSource("refused")
	void anythingElseIsRefusedWhateverItsName(String name, byte[] content) {
		assertThat(FileFormat.of(name, content)).isEmpty();
	}

	@Test
	void longFileIsReadEntirely() {
		byte[] large = new byte[FileFormat.MAX_SIZE];
		System.arraycopy(TestFiles.XLSX, 0, large, 0, TestFiles.XLSX.length);

		assertThat(FileFormat.of("suivi.xlsx", large)).contains(FileFormat.XLSX);
	}

}
