package com.railconnectai.coaches;

import jakarta.persistence.*;

@Entity
@Table(name = "coach_layouts")
public class CoachLayout {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "layout_code", nullable = false, unique = true, length = 40)
    private String layoutCode;

    @Column(name = "coach_class", nullable = false, length = 20)
    private String coachClass;

    @Column(name = "total_berths", nullable = false)
    private int totalBerths;

    @Column(length = 255)
    private String description;

    @Column(name = "panoramic_media_key", length = 150)
    private String panoramicMediaKey;

    protected CoachLayout() {
    }

    public Long getId() {
        return id;
    }

    public String getLayoutCode() {
        return layoutCode;
    }

    public String getCoachClass() {
        return coachClass;
    }

    public int getTotalBerths() {
        return totalBerths;
    }

    public String getDescription() {
        return description;
    }

    public String getPanoramicMediaKey() {
        return panoramicMediaKey;
    }
}
