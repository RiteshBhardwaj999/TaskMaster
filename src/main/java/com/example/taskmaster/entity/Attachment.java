package com.example.taskmaster.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/**
 * Attachment entity — stores metadata about uploaded files.
 *
 * Why store file path instead of file content (BLOB)?
 *   Storing large files in the DB degrades performance. Instead, we save files
 *   to the filesystem (or cloud storage like S3 in production) and only store
 *   the path/URL in the database. This keeps the DB lean and fast.
 */
@Entity
@Table(name = "attachments")
@Getter @Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Attachment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String fileName;      // Original file name

    @Column(nullable = false)
    private String storedFileName; // UUID-based name to avoid collisions

    @Column(nullable = false)
    private String filePath;      // Path on the server filesystem

    private String contentType;   // MIME type (e.g., "image/png")

    private Long fileSize;        // Size in bytes

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "task_id", nullable = false)
    private Task task;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "uploaded_by", nullable = false)
    private User uploadedBy;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime uploadedAt;
}
