package org.example.backend.model;

import org.example.backend.enums.ConditionType;
import org.example.backend.enums.DriveWheelsType;
import org.example.backend.enums.TransimissionType;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Table(name = "announcements")
@Entity
@Getter
@Setter
public class AnnouncementEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private UserEntity user;

    @Column(name = "title")
    private String title;

    @Column(name = "brand")
    private String brand;

    @Column(name = "model")
    private String model;

    @Column(name = "vin", unique = true)
    private String vin;

    @Column(name = "year")
    private Integer year;

    @Column(name = "price")
    private BigDecimal price;

    @Column(name = "mileage")
    private Integer mileage;

    @Column(name = "body_type")
    private String bodyType;

    @Column(name = "drive_wheels")
    @Enumerated(EnumType.STRING)
    private DriveWheelsType driveWheels;

    @Column(name = "transmission_type")
    @Enumerated(EnumType.STRING)
    private TransimissionType transmissionType;
    private String transmissionVariant;

    @Column(name = "engine_volume")
    private Float engineVolume;

    private String engineType;
    private String steeringWheel;
    private Integer owners;
    private String country;
    private Boolean hasAccidents;
    private Boolean serviceHistory;
    private Boolean negotiable;
    private String contactMethod;

    @Column(name = "photos_managed")
    private Boolean photosManaged;

    @Column(name = "engine_power")
    private Integer enginePower;

    @Column(name = "color")
    private String color;

    @Column(name = "city")
    private String city;

    @Column(name = "description")
    private String description;

    @Column(name = "car_condition")
    @Enumerated(EnumType.STRING)
    private ConditionType carCondition;

    @Column(name = "views_count")
    private Integer viewsCount;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(
            name = "announcement_images",
            joinColumns = @JoinColumn(name = "announcement_id")
    )
    @Column(name = "image_url")
    private List<String> legacyImageUrls = new ArrayList<>();

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "announcement_photos", joinColumns = @JoinColumn(name = "announcement_id"))
    @Column(name = "image_url")
    @OrderColumn(name = "photo_position")
    private List<String> imageUrls = new ArrayList<>();

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @OneToMany(mappedBy = "announcement", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<FavoriteAnnouncementEntity> favoritedBy = new ArrayList<>();
}
