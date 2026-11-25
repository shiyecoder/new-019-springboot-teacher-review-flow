package com.review.service;

import com.review.common.BizException;
import com.review.entity.SysFile;
import com.review.mapper.SysFileMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 文件服务：上传落盘到项目根 uploads/<年月>/，返回相对路径。
 * 数据库只存相对路径，便于迁移；同时写 sys_file 便于清理与防盗链。
 */
@Service
public class FileService {

    private final SysFileMapper fileMapper;

    @Value("${app.upload-dir:./uploads}")
    private String uploadDir;

    public FileService(SysFileMapper fileMapper) {
        this.fileMapper = fileMapper;
    }

    public Map<String, Object> upload(MultipartFile file, String bizType, Long uploaderId) {
        if (file == null || file.isEmpty()) {
            throw new BizException(400, "请选择要上传的文件");
        }
        String origin = file.getOriginalFilename() == null ? "file" : file.getOriginalFilename();
        String ext = "";
        int dot = origin.lastIndexOf('.');
        if (dot >= 0) {
            ext = origin.substring(dot).toLowerCase();
        }
        if (!ext.matches("\\.(jpg|jpeg|png|webp|gif|pdf|doc|docx|xls|xlsx)\\b")) {
            throw new BizException(400, "仅支持图片与办公文档：" + ext);
        }
        String month = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMM"));
        File dir = new File(uploadDir, month);
        if (!dir.exists() && !dir.mkdirs()) {
            throw new BizException(500, "上传目录创建失败");
        }
        String name = UUID.randomUUID().toString().replace("-", "") + ext;
        try {
            file.transferTo(new File(dir, name));
        } catch (IOException e) {
            throw new BizException(500, "文件保存失败：" + e.getMessage());
        }

        SysFile row = new SysFile();
        row.setBizType(bizType == null ? "common" : bizType);
        row.setOriginName(origin);
        row.setStoragePath("/uploads/" + month + "/" + name);
        row.setFileSize(file.getSize());
        row.setMimeType(file.getContentType());
        row.setUploaderId(uploaderId);
        row.setCreateTime(LocalDateTime.now());
        fileMapper.insert(row);

        Map<String, Object> data = new HashMap<>();
        data.put("fileId", row.getId());
        data.put("url", row.getStoragePath());
        data.put("originName", origin);
        return data;
    }
}
