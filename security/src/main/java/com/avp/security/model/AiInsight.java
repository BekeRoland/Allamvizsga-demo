package com.avp.security.model;

import com.avp.security.user.User;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(
        name = "ai_insights",
        uniqueConstraints = @UniqueConstraint(
                columnNames = {"user_id", "period"}
)

)
public class AiInsight {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    @JsonIgnore
    private User user;

    @Column(nullable = false, length = 7)
    private String period;

    @Column(name = "input_hash", nullable = false, length = 64)
    private String inputHash;

    @Column(name = "insight_json", nullable = false, columnDefinition = "TEXT")
    private String insightJson;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private AiInsightStatus status;

    @Column(name = "generated_at", nullable = false)
    private LocalDateTime generatedAt;

}
