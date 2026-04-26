package com.sipanblog.sipanblogsystem.Config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.JsonSerializer;
import java.io.IOException;
import com.sipanblog.sipanblogsystem.Enum.UserStatusEnum;
import com.sipanblog.sipanblogsystem.Enum.UserTypeEnum;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Jackson 序列化配置
 */
@Configuration
public class JacksonConfig {

    @Bean
  public ObjectMapper objectMapper(Jackson2ObjectMapperBuilder builder) {
        ObjectMapper objectMapper = builder.createXmlMapper(false).build();
        
        // 配置日期格式化：将 LocalDateTime 格式化为 "yyyy-MM-dd HH:mm:ss"
        objectMapper.setDateFormat(new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss"));
        
        // 注册自定义序列化模块
        SimpleModule simpleModule = new SimpleModule();
        
        // 配置 LocalDateTime 序列化
        simpleModule.addSerializer(LocalDateTime.class, new JsonSerializer<LocalDateTime>() {
            @Override
            public void serialize(LocalDateTime value, JsonGenerator jsonGenerator, SerializerProvider serializerProvider) throws IOException {
                try {
                    String formatted = value.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
                    jsonGenerator.writeString(formatted);
                } catch (Exception e) {
                    throw new RuntimeException("LocalDateTime 序列化失败", e);
                }
            }
        });
        
        // 配置 LocalDateTime 反序列化
        simpleModule.addDeserializer(LocalDateTime.class, new com.fasterxml.jackson.databind.JsonDeserializer<LocalDateTime>() {
            @Override
            public LocalDateTime deserialize(com.fasterxml.jackson.core.JsonParser p, com.fasterxml.jackson.databind.DeserializationContext ctxt) throws IOException {
                String date = p.getText();
                try {
                    return LocalDateTime.parse(date, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
                } catch (Exception e) {
                    throw new RuntimeException("LocalDateTime 反序列化失败：" + date, e);
                }
            }
        });
        
        // 配置枚举序列化 - 只返回 value 值
        simpleModule.addSerializer(UserStatusEnum.class, new JsonSerializer<UserStatusEnum>() {
            @Override
            public void serialize(UserStatusEnum value, JsonGenerator jsonGenerator, SerializerProvider serializerProvider) throws IOException {
                try {
                    jsonGenerator.writeNumber(value.getValue());
                } catch (Exception e) {
                    throw new RuntimeException("UserStatusEnum 序列化失败", e);
                }
            }
        });
        
        simpleModule.addSerializer(UserTypeEnum.class, new JsonSerializer<UserTypeEnum>() {
            @Override
            public void serialize(UserTypeEnum value, JsonGenerator jsonGenerator, SerializerProvider serializerProvider) throws IOException {
                try {
                    jsonGenerator.writeNumber(value.getValue());
                } catch (Exception e) {
                    throw new RuntimeException("UserTypeEnum 序列化失败", e);
                }
            }
        });
        
        objectMapper.registerModule(simpleModule);
        
      return objectMapper;
    }
}
