package com.example.wework.message;

import com.example.wework.exception.WeWorkException;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONArray;
import org.json.JSONObject;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 企业微信消息构建器
 * 基于企业微信官方文档的消息格式规范
 * 支持多种消息类型：文本、流式消息、模板卡片等
 * 参考：https://developer.work.weixin.qq.com/document/path/100719
 */
@Slf4j
@Service
public class WeWorkMessageBuilder {

    /**
     * 构建文本回复消息（智能机器人格式）
     * 参考：https://developer.work.weixin.qq.com/document/path/91770
     *
     * @param content  消息内容
     * @return JSON格式的消息字符串
     */
    public String buildTextMessage(String content) {
        log.info("[消息构建] 开始构建文本消息");
        
        if (!StringUtils.hasText(content)) {
            log.warn("[消息构建] 文本消息内容为空，无法构建消息");
            throw WeWorkException.validationError("文本消息内容不能为空");
        }
        
        log.debug("[消息构建] 文本消息内容长度: {}", content.length());
        log.debug("[消息构建] 文本消息内容: {}", content);

        try {
            JSONObject message = new JSONObject();
            message.put("msgtype", "text");
            
            JSONObject text = new JSONObject();
            text.put("content", content);
            message.put("text", text);
            
            String result = message.toString();
            log.info("[消息构建] 文本消息构建成功 - 内容长度: {}, 消息长度: {}", content.length(), result.length());
            log.debug("[消息构建] 构建的文本消息JSON: {}", result);
            
            return result;
            
        } catch (Exception e) {
            log.error("[消息构建] 构建文本消息时发生异常 - 错误信息: {}", e.getMessage(), e);
            throw WeWorkException.messageError("构建文本消息失败: " + e.getMessage(), e);
        }
    }

    /**
     * 构建流式消息回复（智能机器人格式）
     * 参考：https://developer.work.weixin.qq.com/document/path/101031
     *
     * @param streamId 流式消息ID
     * @param content  消息内容（支持Markdown格式）
     * @param finished 是否为最后一条流式消息
     * @return JSON格式的消息字符串
     */
    public String buildStreamMessage(String streamId, String content, boolean finished) {
        log.info("[消息构建] 开始构建流式消息 - 流ID: {}, 是否结束: {}", streamId, finished);
        
        if (!StringUtils.hasText(content)) {
            log.warn("[消息构建] 流式消息内容为空，无法构建消息");
            throw WeWorkException.validationError("流式消息内容不能为空");
        }
        
        log.debug("[消息构建] 流式消息内容长度: {}", content.length());
        log.debug("[消息构建] 流式消息内容: {}", content);

        try {
            JSONObject message = new JSONObject();
            message.put("msgtype", "stream");

            JSONObject stream = new JSONObject();
            if (StringUtils.hasText(streamId)) {
                stream.put("id", streamId);
                log.debug("[消息构建] 设置流式消息ID: {}", streamId);
            } else {
                log.debug("[消息构建] 流式消息ID为空，将由系统自动生成");
            }
            
            stream.put("finish", finished);
            stream.put("content", content);
            message.put("stream", stream);
            
            String result = message.toString();
            log.info("[消息构建] 流式消息构建成功 - 流ID: {}, 是否结束: {}, 内容长度: {}, 消息长度: {}", 
                    streamId, finished, content.length(), result.length());
            log.debug("[消息构建] 构建的流式消息JSON: {}", result);
            
            return result;
            
        } catch (Exception e) {
            log.error("[消息构建] 构建流式消息时发生异常 - 流ID: {}, 错误信息: {}", streamId, e.getMessage(), e);
            throw WeWorkException.messageError("构建流式消息失败: " + e.getMessage(), e);
        }
    }

    /**
     * 构建带图片的流式消息（仅在最后一条消息时支持，智能机器人格式）
     * 参考：https://developer.work.weixin.qq.com/document/path/101031
     *
     * @param streamId   流式消息ID
     * @param content    消息内容
     * @param imageItems 图片列表（base64编码和MD5值）
     * @return JSON格式的消息字符串
     */
    public String buildStreamMessageWithImages(String streamId, String content, List<ImageItem> imageItems) {
        int imageCount = imageItems != null ? imageItems.size() : 0;
        log.info("[消息构建] 开始构建带图片的流式消息 - 流ID: {}, 图片数量: {}", streamId, imageCount);
        
        if (!StringUtils.hasText(content)) {
            log.warn("[消息构建] 带图片流式消息内容为空");
        }
        
        log.debug("[消息构建] 带图片流式消息内容长度: {}", content != null ? content.length() : 0);
        log.debug("[消息构建] 带图片流式消息内容: {}", content);

        try {
            JSONObject message = new JSONObject();
            message.put("msgtype", "stream");

            JSONObject stream = new JSONObject();
            if (StringUtils.hasText(streamId)) {
                stream.put("id", streamId);
                log.debug("[消息构建] 设置带图片流式消息ID: {}", streamId);
            } else {
                log.debug("[消息构建] 带图片流式消息ID为空，将由系统自动生成");
            }
            
            stream.put("finish", true); // 带图片的消息必须是最后一条
            stream.put("content", content);
            log.debug("[消息构建] 带图片的流式消息必须为最后一条，设置finish=true");

            // 添加图片项
            int validImageCount = 0;
            if (imageItems != null && !imageItems.isEmpty()) {
                log.debug("[消息构建] 开始处理图片项，总数: {}", imageItems.size());
                JSONArray msgItems = new JSONArray();
                
                for (int i = 0; i < imageItems.size(); i++) {
                    ImageItem item = imageItems.get(i);
                    if (item.isValid()) {
                        JSONObject msgItem = new JSONObject();
                        msgItem.put("msgtype", "image");
                        
                        JSONObject image = new JSONObject();
                        image.put("base64", item.getBase64());
                        image.put("md5", item.getMd5());
                        msgItem.put("image", image);
                        
                        msgItems.put(msgItem);
                        validImageCount++;
                        log.debug("[消息构建] 添加有效图片项 {}/{} - MD5: {}, Base64长度: {}", 
                                i + 1, imageItems.size(), item.getMd5(), item.getBase64().length());
                    } else {
                        log.warn("[消息构建] 跳过无效图片项 {}/{} - Base64或MD5为空", i + 1, imageItems.size());
                    }
                }
                
                if (msgItems.length() > 0) {
                    stream.put("msg_item", msgItems);
                    log.debug("[消息构建] 成功添加 {} 个有效图片项到消息中", validImageCount);
                } else {
                    log.warn("[消息构建] 没有有效的图片项可添加");
                }
            } else {
                log.debug("[消息构建] 图片列表为空，构建纯文本流式消息");
            }

            message.put("stream", stream);
            
            String result = message.toString();
            log.info("[消息构建] 带图片的流式消息构建成功 - 流ID: {}, 内容长度: {}, 有效图片数: {}, 消息长度: {}", 
                    streamId, content != null ? content.length() : 0, validImageCount, result.length());
            log.debug("[消息构建] 构建的带图片流式消息JSON: {}", result);
            
            return result;
            
        } catch (Exception e) {
            log.error("[消息构建] 构建带图片的流式消息时发生异常 - 流ID: {}, 图片数量: {}, 错误信息: {}", 
                    streamId, imageCount, e.getMessage(), e);
            throw WeWorkException.messageError("构建带图片的流式消息失败: " + e.getMessage(), e);
        }
    }

    /**
     * 构建文本通知模板卡片（智能机器人格式）
     * 参考：https://developer.work.weixin.qq.com/document/path/101032
     *
     * @param title       主标题
     * @param description 描述
     * @param taskId      任务ID
     * @return JSON格式的消息字符串
     */
    public String buildTextNoticeCard(String title, String description, String taskId) {
        log.info("[消息构建] 开始构建文本通知模板卡片 - 标题: {}, 任务ID: {}", title, taskId);
        
        if (!StringUtils.hasText(title)) {
            log.warn("[消息构建] 模板卡片标题为空");
        }
        
        log.debug("[消息构建] 模板卡片参数 - 标题: {}, 描述: {}, 任务ID: {}", title, description, taskId);

        try {
            JSONObject message = new JSONObject();
            message.put("msgtype", "template_card");

            JSONObject templateCard = new JSONObject();
            templateCard.put("card_type", "text_notice");
            log.debug("[消息构建] 设置模板卡片类型为text_notice");

            // 主标题
            if (StringUtils.hasText(title)) {
                JSONObject mainTitle = new JSONObject();
                mainTitle.put("title", title);
                
                if (StringUtils.hasText(description)) {
                    mainTitle.put("desc", description);
                    log.debug("[消息构建] 添加模板卡片描述，长度: {}", description.length());
                } else {
                    log.debug("[消息构建] 模板卡片描述为空");
                }
                
                templateCard.put("main_title", mainTitle);
                log.debug("[消息构建] 设置模板卡片主标题");
            } else {
                log.warn("[消息构建] 模板卡片标题为空，可能影响显示效果");
            }

            // 任务ID
            if (StringUtils.hasText(taskId)) {
                templateCard.put("task_id", taskId);
                log.debug("[消息构建] 设置模板卡片任务ID: {}", taskId);
            } else {
                log.debug("[消息构建] 模板卡片任务ID为空");
            }

            message.put("template_card", templateCard);
            
            String result = message.toString();
            log.info("[消息构建] 文本通知模板卡片构建成功 - 标题: {}, 任务ID: {}, 消息长度: {}", 
                    title, taskId, result.length());
            log.debug("[消息构建] 构建的模板卡片JSON: {}", result);
            
            return result;
            
        } catch (Exception e) {
            log.error("[消息构建] 构建文本通知模板卡片时发生异常 - 标题: {}, 错误信息: {}", title, e.getMessage(), e);
            throw WeWorkException.messageError("构建文本通知模板卡片失败: " + e.getMessage(), e);
        }
    }

    /**
     * 构建Markdown消息（智能机器人格式）
     * 参考：https://developer.work.weixin.qq.com/document/path/91770
     *
     * @param content  Markdown内容
     * @return JSON格式的消息字符串
     */
    public String buildMarkdownMessage(String content) {
        log.info("[消息构建] 开始构建Markdown消息");
        
        if (!StringUtils.hasText(content)) {
            log.warn("[消息构建] Markdown消息内容为空，无法构建消息");
            throw WeWorkException.validationError("Markdown消息内容不能为空");
        }
        
        log.debug("[消息构建] Markdown消息内容长度: {}", content.length());
        log.debug("[消息构建] Markdown消息内容: {}", content);

        try {
            JSONObject message = new JSONObject();
            message.put("msgtype", "markdown");
            
            JSONObject markdown = new JSONObject();
            markdown.put("content", content);
            message.put("markdown", markdown);
            
            String result = message.toString();
            log.info("[消息构建] Markdown消息构建成功 - 内容长度: {}, 消息长度: {}", content.length(), result.length());
            log.debug("[消息构建] 构建的Markdown消息JSON: {}", result);
            
            return result;
            
        } catch (Exception e) {
            log.error("[消息构建] 构建Markdown消息时发生异常 - 错误信息: {}", e.getMessage(), e);
            throw WeWorkException.messageError("构建Markdown消息失败: " + e.getMessage(), e);
        }
    }

    /**
     * 构建欢迎语消息（进入会话时使用）
     * 参考：https://developer.work.weixin.qq.com/document/path/91770
     *
     * @param welcomeText 欢迎文本
     * @return JSON格式的消息字符串
     */
    public String buildWelcomeMessage(String welcomeText) {
        log.info("[消息构建] 开始构建欢迎语消息");
        
        String originalText = welcomeText;
        if (!StringUtils.hasText(welcomeText)) {
            welcomeText = "您好！我是AI智能助手，有什么可以帮助您的吗？";
            log.debug("[消息构建] 欢迎文本为空，使用默认欢迎语");
        } else {
            log.debug("[消息构建] 使用自定义欢迎文本，长度: {}", welcomeText.length());
        }
        
        log.debug("[消息构建] 欢迎语内容: {}", welcomeText);
        
        try {
            String result = buildTextMessage(welcomeText);
            if (result != null) {
                log.info("[消息构建] 欢迎语消息构建成功 - 是否使用默认文本: {}, 消息长度: {}", 
                        !StringUtils.hasText(originalText), result.length());
            } else {
                log.error("[消息构建] 欢迎语消息构建失败");
            }
            return result;
            
        } catch (Exception e) {
            log.error("[消息构建] 构建欢迎语消息时发生异常 - 错误信息: {}", e.getMessage(), e);
            throw WeWorkException.messageError("构建欢迎语消息失败: " + e.getMessage(), e);
        }
    }



    /**
     * 图片项数据类
     */
    public static class ImageItem {
        private String base64;
        private String md5;

        public ImageItem(String base64, String md5) {
            this.base64 = base64;
            this.md5 = md5;
        }

        public boolean isValid() {
            return StringUtils.hasText(base64) && StringUtils.hasText(md5);
        }

        public String getBase64() {
            return base64;
        }

        public String getMd5() {
            return md5;
        }
    }

    /**
     * 消息类型枚举
     */
    public enum MessageType {
        TEXT("text"),
        STREAM("stream"),
        TEMPLATE_CARD("template_card"),
        STREAM_WITH_TEMPLATE_CARD("stream_with_template_card");

        private final String type;

        MessageType(String type) {
            this.type = type;
        }

        public String getType() {
            return type;
        }
    }
}