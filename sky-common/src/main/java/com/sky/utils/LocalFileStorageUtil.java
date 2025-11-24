package com.sky.utils;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * 本地文件存储工具类
 */
@Data
@AllArgsConstructor
@Slf4j
public class LocalFileStorageUtil {

    private String uploadPath; // 文件上传路径
    private String accessUrl;  // 文件访问URL前缀

    /**
     * 文件上传
     *
     * @param file 上传的文件
     * @param fileName 文件名
     * @return 文件访问路径
     */
    public String upload(MultipartFile file, String fileName) throws IOException {
        // 按日期分类存储
        String dateFolder = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        String relativePath = dateFolder + File.separator + fileName;
        
        // 创建完整的文件路径
        Path uploadDir = Paths.get(uploadPath, dateFolder);
        if (!Files.exists(uploadDir)) {
            Files.createDirectories(uploadDir);
        }

        // 保存文件
        Path filePath = Paths.get(uploadPath, relativePath);
        file.transferTo(filePath.toFile());

        // 返回文件访问URL
        String fileUrl = accessUrl + "/" + relativePath.replace(File.separator, "/");
        log.info("文件上传成功，访问路径：{}", fileUrl);

        return fileUrl;
    }

    /**
     * 文件上传（使用字节数组）
     *
     * @param bytes 文件字节数组
     * @param fileName 文件名
     * @return 文件访问路径
     */
    public String upload(byte[] bytes, String fileName) throws IOException {
        // 按日期分类存储
        String dateFolder = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        String relativePath = dateFolder + File.separator + fileName;
        
        // 创建完整的文件路径
        Path uploadDir = Paths.get(uploadPath, dateFolder);
        if (!Files.exists(uploadDir)) {
            Files.createDirectories(uploadDir);
        }

        // 保存文件
        Path filePath = Paths.get(uploadPath, relativePath);
        Files.write(filePath, bytes);

        // 返回文件访问URL
        String fileUrl = accessUrl + "/" + relativePath.replace(File.separator, "/");
        log.info("文件上传成功，访问路径：{}", fileUrl);

        return fileUrl;
    }

    /**
     * 删除文件
     *
     * @param fileName 文件名（相对路径）
     * @return 是否删除成功
     */
    public boolean delete(String fileName) {
        try {
            Path filePath = Paths.get(uploadPath, fileName);
            if (Files.exists(filePath)) {
                Files.delete(filePath);
                log.info("文件删除成功：{}", fileName);
                return true;
            }
            return false;
        } catch (IOException e) {
            log.error("文件删除失败：{}", fileName, e);
            return false;
        }
    }
}

