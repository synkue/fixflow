package com.fixflow.service.impl;

import com.fixflow.common.BizException;
import com.fixflow.service.FileService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * 本地文件存储适配器：实现类型/大小校验。后续可替换为对象存储（OSS/S3）适配实现。
 */
@Slf4j
@Service
public class FileServiceImpl implements FileService {

    @Value("${fixflow.storage.local-path:./uploads}")
    private String localPath;
    @Value("${fixflow.storage.public-base-url:/files}")
    private String publicBaseUrl;
    @Value("${fixflow.storage.max-size-mb:20}")
    private long maxSizeMb;
    @Value("${fixflow.storage.allowed-extensions:jpg,jpeg,png,gif,webp,bmp,mp4,mov,pdf,doc,docx,xls,xlsx}")
    private String allowedExtensions;

    @Override
    public Map<String, Object> upload(MultipartFile file, String category) {
        if (file == null || file.isEmpty()) {
            throw new BizException(400, "请选择要上传的文件");
        }
        if (file.getSize() > maxSizeMb * 1024 * 1024) {
            throw new BizException(400, "文件大小不能超过 " + maxSizeMb + "MB");
        }
        String original = file.getOriginalFilename() == null ? "file" : file.getOriginalFilename();
        String ext = "";
        int dot = original.lastIndexOf('.');
        if (dot >= 0) {
            ext = original.substring(dot + 1).toLowerCase();
        }
        Set<String> allowed = new HashSet<>();
        for (String e : allowedExtensions.split(",")) {
            allowed.add(e.trim().toLowerCase());
        }
        if (!allowed.contains(ext)) {
            throw new BizException(400, "不支持的文件类型: " + (ext.isEmpty() ? "未知" : ext));
        }
        String safeCategory = category == null || category.isBlank() ? "common" : category.replaceAll("[^a-zA-Z0-9_-]", "");
        if (safeCategory.isEmpty()) {
            safeCategory = "common";
        }
        String dateDir = DateTimeFormatter.ofPattern("yyyyMM").format(LocalDate.now());
        String storedName = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        Path base = Paths.get(localPath).toAbsolutePath().normalize();
        Path dir = base.resolve(safeCategory).resolve(dateDir).normalize();
        if (!dir.startsWith(base)) {
            throw new BizException(400, "非法的存储路径");
        }
        try {
            Files.createDirectories(dir);
            Path target = dir.resolve(storedName).normalize();
            file.transferTo(target.toFile());
        } catch (IOException e) {
            log.error("文件保存失败", e);
            throw new BizException(500, "文件保存失败，请稍后重试");
        }
        String baseUrl = publicBaseUrl.endsWith("/") ? publicBaseUrl.substring(0, publicBaseUrl.length() - 1) : publicBaseUrl;
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("url", baseUrl + "/" + safeCategory + "/" + dateDir + "/" + storedName);
        result.put("fileName", original);
        result.put("size", file.getSize());
        return result;
    }
}
