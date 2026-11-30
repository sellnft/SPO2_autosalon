package org.example.backend.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.sql.Timestamp;

@Table(name = "announcement_photos")
@Entity
@Getter
@Setter
public class AnnouncementPhotoEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "announcement_id", nullable = false)
    private AnnouncementEntity announcement;

    @Column(name = "sort_order")
    private Integer sortOrder;

    @Column(name = "created_at")
    private Timestamp created_at;
}
