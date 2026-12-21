package com.musomi.manager.service;

import java.util.List;
import java.util.Optional;

import com.musomi.manager.dto.request.UpdateStudentRequest;
import com.musomi.manager.entity.School;
import com.musomi.manager.entity.Student;
import com.musomi.manager.repository.ClassRepository;
import com.musomi.manager.repository.GuardianRepository;
import com.musomi.manager.repository.StreamRepository;
import com.musomi.manager.repository.StudentRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StudentServiceTest {

    private static final Long SCHOOL_ID = 1L;
    private static final Long USER_ID = 2L;
    private static final Long STUDENT_ID = 3L;

    @Mock
    private StudentRepository studentRepository;

    @Mock
    private GuardianRepository guardianRepository;

    @Mock
    private ClassRepository classRepository;

    @Mock
    private StreamRepository streamRepository;

    @Mock
    private AuditService auditService;

    @InjectMocks
    private StudentService studentService;

    @Test
    @DisplayName("updating a student to inactive also clears the active flag")
    void updateStudentToInactiveClearsActiveFlag() {
        Student student = student();
        when(studentRepository.findByIdAndSchoolId(STUDENT_ID, SCHOOL_ID))
                .thenReturn(Optional.of(student));
        when(studentRepository.save(any(Student.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(guardianRepository.findByStudentId(STUDENT_ID)).thenReturn(List.of());

        var response = studentService.updateStudent(STUDENT_ID, SCHOOL_ID, USER_ID,
                new UpdateStudentRequest("Taylor Student", "F", null, null, null, "INACTIVE"));

        assertThat(response.status()).isEqualTo("INACTIVE");
        assertThat(response.isActive()).isFalse();
        assertThat(student.getIsActive()).isFalse();
        verify(studentRepository).save(student);
    }

    @Test
    @DisplayName("updating a student to active also sets the active flag")
    void updateStudentToActiveSetsActiveFlag() {
        Student student = student();
        student.setStatus("INACTIVE");
        student.setIsActive(false);
        when(studentRepository.findByIdAndSchoolId(STUDENT_ID, SCHOOL_ID))
                .thenReturn(Optional.of(student));
        when(studentRepository.save(any(Student.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(guardianRepository.findByStudentId(STUDENT_ID)).thenReturn(List.of());

        var response = studentService.updateStudent(STUDENT_ID, SCHOOL_ID, USER_ID,
                new UpdateStudentRequest("Taylor Student", "F", null, null, null, "ACTIVE"));

        assertThat(response.status()).isEqualTo("ACTIVE");
        assertThat(response.isActive()).isTrue();
        assertThat(student.getIsActive()).isTrue();
        verify(studentRepository).save(student);
    }

    @Test
    @DisplayName("deactivation sets both status and active flag")
    void deactivateStudentUpdatesStatusAndActiveFlag() {
        Student student = student();
        when(studentRepository.findByIdAndSchoolId(STUDENT_ID, SCHOOL_ID))
                .thenReturn(Optional.of(student));
        when(studentRepository.save(any(Student.class))).thenAnswer(invocation -> invocation.getArgument(0));

        studentService.deactivateStudent(STUDENT_ID, SCHOOL_ID, USER_ID);

        assertThat(student.getStatus()).isEqualTo("INACTIVE");
        assertThat(student.getIsActive()).isFalse();
        verify(studentRepository).save(student);
        verify(auditService).log("STUDENT_DEACTIVATED", "Student", STUDENT_ID, USER_ID, SCHOOL_ID);
    }

    private Student student() {
        return Student.builder()
                .id(STUDENT_ID)
                .school(School.builder().id(SCHOOL_ID).build())
                .admissionNumber("ADM-003")
                .fullName("Taylor Student")
                .status("ACTIVE")
                .isActive(true)
                .build();
    }
}
