package com.whoamizq.codebbs.model;

import lombok.Data;

@Data
public class FileStorage {
    private String id;
    private String originalName;
    private String contentType;
    private Long fileSize;
    private byte[] data;
    private Long gmtCreate;
}
