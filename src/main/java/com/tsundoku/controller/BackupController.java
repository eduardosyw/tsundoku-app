package com.tsundoku.controller;

import java.time.LocalDate;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

import com.tsundoku.dto.Backup;
import com.tsundoku.service.BackupService;

@Controller
public class BackupController {

	private final BackupService backupService;

	public BackupController(BackupService backupService) {
		this.backupService = backupService;
	}

	/** O "attachment" faz o navegador baixar o arquivo em vez de mostrar o JSON na tela. */
	@GetMapping("/backup")
	public ResponseEntity<Backup> download() {
		String fileName = "tsundoku-" + LocalDate.now() + ".json";
		return ResponseEntity.ok()
				.header(HttpHeaders.CONTENT_DISPOSITION,
						ContentDisposition.attachment().filename(fileName).build().toString())
				.contentType(MediaType.APPLICATION_JSON)
				.body(backupService.create());
	}

}
