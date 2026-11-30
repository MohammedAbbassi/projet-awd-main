package com.esprit.awd.marketing.dto;

import com.esprit.awd.marketing.entity.ContentType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class ContentRequest {

    @NotBlank(message = "Le titre du contenu est obligatoire")
    @Size(max = 200, message = "Le titre ne doit pas depasser 200 caracteres")
    private String title;

    @Size(max = 2000, message = "La description ne doit pas depasser 2000 caracteres")
    private String description;

    @Size(max = 1000, message = "L'URL media ne doit pas depasser 1000 caracteres")
    @Pattern(regexp = "^$|https?://\\S+", message = "mediaUrl doit etre une URL HTTP/HTTPS valide")
    private String mediaUrl;

    private ContentType contentType;

    public ContentRequest() {}

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getMediaUrl() { return mediaUrl; }
    public void setMediaUrl(String mediaUrl) { this.mediaUrl = mediaUrl; }
    public ContentType getContentType() { return contentType; }
    public void setContentType(ContentType contentType) { this.contentType = contentType; }
}
