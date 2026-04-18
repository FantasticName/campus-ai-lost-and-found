package io.github.fantasticname.campusailostandfound.service.impl;

import com.volcengine.ark.runtime.model.completion.chat.ChatCompletionRequest;
import com.volcengine.ark.runtime.model.completion.chat.ChatMessage;
import com.volcengine.ark.runtime.model.completion.chat.ChatMessageRole;
import com.volcengine.ark.runtime.service.ArkService;
import io.github.fantasticname.campusailostandfound.config.AiProperties;
import io.github.fantasticname.campusailostandfound.service.ai.AiService;
import io.github.fantasticname.campusailostandfound.util.FileUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import java.io.File;
import java.nio.file.Files;
import java.util.*;
import java.util.concurrent.CompletableFuture;

/**
 * AI 服务实现类 (使用火山引擎 Ark SDK)
 */
@Service
@Slf4j
public class AiServiceImpl implements AiService {

    @Autowired
    private AiProperties aiProperties;

    private ArkService arkService;

    @PostConstruct
    public void init() {
        if (aiProperties.isEnabled() && "volcengine".equals(aiProperties.getProvider())) {
            try {
                this.arkService = ArkService.builder()
                        .apiKey(aiProperties.getApiKey())
                        .build();
                log.info("火山引擎 ArkService 初始化成功, ModelId: {}", aiProperties.getModelId());
            } catch (Exception e) {
                log.error("火山引擎 ArkService 初始化失败", e);
            }
        }
    }

    @Override
    public String generateDescription(String itemName, String location, String userDescription, String imagePath) {
        if (arkService == null) {
            log.warn("AI 服务未启用或 ArkService 初始化失败");
            return "AI 服务暂时不可用";
        }

        try {
            String promptText = String.format(
                "你是一个校园失物招领平台的助手。请根据以下物品信息，生成一段简洁、友好且详细的物品描述。\n" +
                "物品名称：%s\n" +
                "地点：%s\n" +
                "原描述：%s\n" +
                "要求：简洁客观，50-100字，直接返回结果。如果是证件类请提醒核对信息。",
                itemName, location, userDescription
            );

            // 暂时仅使用纯文本，忽略图片（快速修复）
            String content = promptText;

            ChatCompletionRequest request = ChatCompletionRequest.builder()
                    .model(aiProperties.getModelId())
                    .messages(Collections.singletonList(
                            ChatMessage.builder()
                                    .role(ChatMessageRole.USER)
                                    .content(content)   // 现在明确是 String
                                    .build()
                    ))
                    .build();

            String result = arkService.createChatCompletion(request)
                    .getChoices().get(0).getMessage().getContent().toString();
            
            log.info("AI 描述生成成功: itemName={}, result={}", itemName, result);
            return result;
        } catch (Exception e) {
            log.error("AI 生成描述失败: itemName={}", itemName, e);
            return "生成描述失败，请稍后重试";
        }
    }

    private String getBase64Image(String imagePath) {
        try {
            // 处理相对路径
            String path = imagePath;
            if (path.startsWith("/upload/")) {
                path = path.substring("/upload/".length());
            }
            
            File file = new File(FileUtil.getUploadDir(), path);
            if (file.exists()) {
                byte[] fileContent = Files.readAllBytes(file.toPath());
                return Base64.getEncoder().encodeToString(fileContent);
            } else {
                log.warn("图片文件不存在: {}", file.getAbsolutePath());
            }
        } catch (Exception e) {
            log.error("读取图片并转为 Base64 失败: {}", imagePath, e);
        }
        return null;
    }

    @Override
    public CompletableFuture<String> generateDescriptionAsync(String itemName) {
        return CompletableFuture.supplyAsync(() -> generateDescription(itemName, "", "", null));
    }

    @Override
    public List<Long> searchMatchItems(String description) {
        log.warn("语义搜索功能暂未实现");
        return Collections.emptyList();
    }
}
