package vn.eduone.auth.entity;

import jakarta.persistence.*;
import vn.eduone.auth.entity.converter.SurveyInformationConverter;

import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "users")
@Getter
@Setter
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;

    @Enumerated(EnumType.STRING)
    @Column(name = "auth_status", nullable = false)
    AuthStatus authStatus;

    @Column
    String username;

    @Column(name = "password_hash")
    String passwordHash;

    String name;

    @Enumerated(EnumType.STRING)
    UserType userType;

    @Column(name = "survey_information", columnDefinition = "TEXT")
    @Convert(converter = SurveyInformationConverter.class)
    SurveyInformation surveyInformation;

    @PrePersist
    public void prePersistDefaults() {
        if (authStatus == null) {
            authStatus = AuthStatus.REGISTERED;
        }
    }

}
