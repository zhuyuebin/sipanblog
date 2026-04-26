package com.sipanblog.sipanblogsystem.DTO;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 统一响应 DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResponseDTO<T> {

    /**
     * 状态码
     */
    private Integer code;

    /**
     * 消息
     */
    private String message;

    /**
     * 数据
     */
    private T data;

    /**
     * 成功响应
     */
    public static <T> ResponseDTO<T> success() {
       return ResponseDTO.<T>builder()
                .code(200)
                .message("操作成功")
                .build();
    }

    /**
     * 成功响应（带数据）
     */
    public static <T> ResponseDTO<T> success(T data) {
       return ResponseDTO.<T>builder()
                .code(200)
                .message("操作成功")
                .data(data)
                .build();
    }

    /**
     * 成功响应（带消息和数据）
     */
    public static <T> ResponseDTO<T> success(String message, T data) {
       return ResponseDTO.<T>builder()
                .code(200)
                .message(message)
                .data(data)
                .build();
    }

    /**
     * 失败响应
     */
    public static <T> ResponseDTO<T> error(String message) {
       return ResponseDTO.<T>builder()
                .code(500)
                .message(message)
                .build();
    }

    /**
     * 失败响应（带错误码）
     */
    public static <T> ResponseDTO<T> error(Integer code, String message) {
       return ResponseDTO.<T>builder()
                .code(code)
                .message(message)
                .build();
    }
}
