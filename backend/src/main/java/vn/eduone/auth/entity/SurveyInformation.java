package vn.eduone.auth.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class SurveyInformation {

    /* Shared onboarding info */

    String role;

    String fullName;

    String birthDate;

    String phoneNumber;

    String email;

    String institution;

    String studentClass;

    /* Teacher survey */

    int numOfExperience;

    String mainSubject;

    int hasJointPublicInstitution;

    List<String> certificates;

    String graduateSchool;

    UserDegree degree;

    String teachingStatus;

    /* Student survey */

    List<String> strongestSubjects;

    List<String> weakestSubjects;

    /* Raw snapshots from frontend step forms */

    String teacherStep1Json;

    String teacherStep2Json;

    String studentStep1Json;

    String studentStep2Json;
}
