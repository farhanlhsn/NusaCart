package com.TryCatch.NusaCart.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;

/**
 * Pesan chat. Baris versi lama menyimpan isi di kolom {@code message} (VARCHAR 255) dan jam {@code "HH:mm"}
 * tanpa tanggal di kolom {@code timestamp}; baris baru memakai kolom tambahan {@code content} (maks 2000 karakter)
 * dan {@code created_at}. Skema hanya ditambah, kolom lama tidak diubah.
 */
@MappedSuperclass
public abstract class ChatEntity {

    public static final int MAX_MESSAGE_LENGTH = 2000;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "chat_id")
    protected Integer chatId;

    @Column(name = "sender_id")
    protected Integer senderId;

    @Column(name = "receiver_id")
    protected Integer receiverId;

    /** Isi pesan baris baru. */
    @Column(name = "content", length = MAX_MESSAGE_LENGTH)
    protected String content;

    /** Isi pesan baris lama; hanya dibaca bila {@link #content} null. */
    @Column(name = "message")
    protected String legacyMessage;

    /** Jam kirim baris lama ({@code "HH:mm"}). */
    @Column(name = "timestamp")
    protected String legacyTimestamp;

    /** Waktu kirim; null untuk baris lama. */
    @Column(name = "created_at")
    protected LocalDateTime createdAt;

    public Integer getChatId() {
        return chatId;
    }

    public void setChatId(Integer chatId) {
        this.chatId = chatId;
    }

    public Integer getSenderId() {
        return senderId;
    }

    public void setSenderId(Integer senderId) {
        this.senderId = senderId;
    }

    public Integer getReceiverId() {
        return receiverId;
    }

    public void setReceiverId(Integer receiverId) {
        this.receiverId = receiverId;
    }

    /** Isi pesan, baris baru maupun lama. */
    public String getMessage() {
        return content != null ? content : legacyMessage;
    }

    public void setMessage(String message) {
        this.content = message;
    }

    /** Jam kirim baris lama ({@code "HH:mm"}); null untuk baris baru. */
    public String getLegacyTimestamp() {
        return legacyTimestamp;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
