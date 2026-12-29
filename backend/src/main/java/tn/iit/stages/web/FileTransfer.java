package tn.iit.stages.web;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import tn.iit.stages.dto.FileDownload;
import tn.iit.stages.dto.FileUpload;

/**
 * Files received and sent over HTTP.
 */
public final class FileTransfer {

	private FileTransfer() {
	}

	/**
	 * Returns null if no file was chosen: a browser then sends an empty one without a name.
	 */
	public static FileUpload receive(MultipartFile file) {
		if (file == null || (file.isEmpty() && !StringUtils.hasText(file.getOriginalFilename()))) {
			return null;
		}
		try {
			return new FileUpload(file.getOriginalFilename(), file.getBytes());
		}
		catch (IOException ex) {
			throw new UncheckedIOException(ex);
		}
	}

	/**
	 * Always a download: a file written by someone else is never opened as a page of this
	 * site.
	 */
	public static ResponseEntity<byte[]> send(FileDownload file) {
		return ResponseEntity.ok()
			.header(HttpHeaders.CONTENT_DISPOSITION,
					ContentDisposition.attachment().filename(file.name(), StandardCharsets.UTF_8).build().toString())
			.contentType(MediaType.parseMediaType(file.mediaType()))
			.body(file.content());
	}

}
