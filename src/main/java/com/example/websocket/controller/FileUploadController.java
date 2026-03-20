package com.example.websocket.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import com.example.websocket.model.ApiResponse;
import lombok.extern.slf4j.Slf4j;

import java.io.File;
import java.util.Collections;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/upload")
public class FileUploadController {
    
    @Value("${file.upload.path}")
    private String uploadPath;
    
    @Value("${file.access.url}")
    private String fileAccessUrl;
    
    @PostMapping
    public ResponseEntity<?> uploadFile(@RequestParam("file") MultipartFile file) {
        try {
            if (file.isEmpty()) {
                return ResponseEntity.badRequest()
                    .body(new ApiResponse(false, "请选择文件"));
            }

            // 检查文件类型
            String contentType = file.getContentType();
            if (contentType == null || !contentType.startsWith("image/")) {
                return ResponseEntity.badRequest()
                    .body(new ApiResponse(false, "只支持图片文件"));
            }

            String fileName = UUID.randomUUID().toString() + getFileExtension(file.getOriginalFilename());
            
            // 确保上传目录存在
            File uploadDir = new File(uploadPath);
            if (!uploadDir.exists()) {
                if (!uploadDir.mkdirs()) {
                    throw new RuntimeException("无法创建上传目录");
                }
            }
            
            String filePath = uploadPath + fileName;
            log.info("Saving file to: {}", filePath);
            
            // 保存文件
            File dest = new File(filePath);
            file.transferTo(dest);
            
            // 返回完整的访问URL
            String fileUrl = fileAccessUrl + fileName;
            log.info("File URL: {}", fileUrl);
            
            return ResponseEntity.ok(new ApiResponse(true, "文件上传成功", 
                Collections.singletonMap("url", fileUrl)));
        } catch (Exception e) {
            log.error("文件上传失败", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ApiResponse(false, "文件上传失败: " + e.getMessage()));
        }
    }

    /**
     * 获取文件扩展名
     * @param filename 原始文件名
     * @return 文件扩展名（包含点号）
     */
    private String getFileExtension(String filename) {
        if (filename == null || filename.lastIndexOf(".") == -1) {
            return "";
        }
        return filename.substring(filename.lastIndexOf("."));
    }
} 