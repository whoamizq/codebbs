package com.whoamizq.codebbs.controller;

import com.whoamizq.codebbs.annotation.RateLimit;
import com.whoamizq.codebbs.dto.FileDTO;
import com.whoamizq.codebbs.mapper.FileStorageMapper;
import com.whoamizq.codebbs.model.FileStorage;
import com.whoamizq.codebbs.model.User;
import com.whoamizq.codebbs.storage.StorageProvider;
import com.whoamizq.codebbs.utils.I18nUtil;
import jakarta.servlet.http.HttpSession;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.time.Duration;

@RestController
@Slf4j
public class FileController {

    private final StorageProvider storageProvider;
    private final FileStorageMapper fileStorageMapper;
    private final I18nUtil i18nUtil;

    public FileController(StorageProvider storageProvider,
                          FileStorageMapper fileStorageMapper,
                          I18nUtil i18nUtil) {
        this.storageProvider = storageProvider;
        this.fileStorageMapper = fileStorageMapper;
        this.i18nUtil = i18nUtil;
    }

    @RateLimit(key = "upload", maxRequests = 15, windowSeconds = 60, perUser = true)
    @PostMapping("/file/upload")
    public FileDTO upload(
            @RequestParam(value = "file", required = false) MultipartFile file,
            @RequestParam(value = "editormd-image-file", required = false) MultipartFile legacyFile,
            HttpSession session) {

        FileDTO fileDTO = new FileDTO();
        User user = (User) session.getAttribute("user");
        if (user == null) {
            fileDTO.setSuccess(0);
            fileDTO.setMessage(i18nUtil.get("msg.file.login.required"));
            return fileDTO;
        }

        MultipartFile targetFile = file != null ? file : legacyFile;
        if (targetFile == null || targetFile.isEmpty()) {
            fileDTO.setSuccess(0);
            fileDTO.setMessage(i18nUtil.get("msg.file.empty"));
            return fileDTO;
        }

        try {
            String url = storageProvider.upload(
                    targetFile.getInputStream(),
                    targetFile.getSize(),
                    targetFile.getContentType(),
                    targetFile.getOriginalFilename());
            fileDTO.setSuccess(1);
            fileDTO.setUrl(url);
            fileDTO.setMessage(i18nUtil.get("msg.file.ok"));
            return fileDTO;
        } catch (Exception e) {
            log.error("File upload error", e);
            fileDTO.setSuccess(0);
            fileDTO.setMessage(i18nUtil.get("err.file.upload.fail"));
            return fileDTO;
        }
    }

    @GetMapping("/files/{id:.+}")
    public ResponseEntity<byte[]> getStoredFile(@PathVariable("id") String id) {
        if (StringUtils.isBlank(id) || id.contains("/") || id.contains("\\")) {
            return ResponseEntity.badRequest().build();
        }
        FileStorage file = fileStorageMapper.selectById(id);
        if (file == null || file.getData() == null) {
            return ResponseEntity.notFound().build();
        }
        MediaType mediaType;
        try {
            mediaType = MediaType.parseMediaType(file.getContentType());
        } catch (Exception e) {
            mediaType = MediaType.APPLICATION_OCTET_STREAM;
        }
        return ResponseEntity.ok()
                .contentType(mediaType)
                .contentLength(file.getData().length)
                .cacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePublic().immutable())
                .eTag("\"" + file.getId() + "\"")
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline")
                .body(file.getData());
    }
}
