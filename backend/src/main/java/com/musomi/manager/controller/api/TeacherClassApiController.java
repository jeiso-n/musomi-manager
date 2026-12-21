package com.musomi.manager.controller.api;

import java.util.List;
import java.util.Objects;

import com.musomi.manager.dto.response.ApiResponse;
import com.musomi.manager.dto.response.AssessmentResponse;
import com.musomi.manager.dto.response.AssignmentResponse;
import com.musomi.manager.dto.response.StudentResponse;
import com.musomi.manager.exception.ErrorCode;
import com.musomi.manager.exception.PermissionDeniedException;
import com.musomi.manager.mapper.StudentMapper;
import com.musomi.manager.repository.StudentRepository;
import com.musomi.manager.service.AssessmentService;
import com.musomi.manager.service.TeacherAssignmentService;
import com.musomi.manager.util.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Teacher endpoints for assigned classes and student rosters. */
@RestController
@RequestMapping("/api/v1/teacher/classes")
@RequiredArgsConstructor
@PreAuthorize("hasRole('TEACHER')")
public class TeacherClassApiController {

    private final TeacherAssignmentService teacherAssignmentService;
    private final StudentRepository studentRepository;
    private final AssessmentService assessmentService;

    /** Lists the teacher's assigned class, stream, and subject combinations. */
    @GetMapping
    public ApiResponse<List<ClassStreamResponse>> listClasses() {
        List<ClassStreamResponse> classes = teacherAssignmentService.listAssignments(
                        CurrentUser.getSchoolId(), CurrentUser.getUserId())
                .stream()
                .map(this::toClassStreamResponse)
                .toList();
        return ApiResponse.success(classes);
    }

    /** Lists active students in a class stream. */
    @GetMapping("/{classId}/streams/{streamId}/students")
    public ApiResponse<List<StudentResponse>> listStudents(
            @PathVariable Long classId,
            @PathVariable Long streamId) {
        if (!teacherAssignmentService.isAssignedToClassStream(
                CurrentUser.getSchoolId(), CurrentUser.getUserId(), classId, streamId)) {
            throw new PermissionDeniedException(ErrorCode.NOT_YOUR_CLASS);
        }
        List<StudentResponse> students = StudentMapper.toResponseList(
                studentRepository.findByCurrentClassIdAndIsActiveTrue(classId).stream()
                        .filter(student -> student.getSchool() != null
                                && CurrentUser.getSchoolId().equals(student.getSchool().getId())
                                && student.getCurrentStream() != null
                                && streamId.equals(student.getCurrentStream().getId()))
                        .toList());
        return ApiResponse.success(students);
    }

    /** Lists active students in a class for teachers assigned to the whole class. */
    @GetMapping("/{classId}/students")
    public ApiResponse<List<StudentResponse>> listWholeClassStudents(@PathVariable Long classId) {
        if (!teacherAssignmentService.isAssignedToWholeClass(
                CurrentUser.getSchoolId(), CurrentUser.getUserId(), classId)) {
            throw new PermissionDeniedException(ErrorCode.NOT_YOUR_CLASS);
        }
        List<StudentResponse> students = StudentMapper.toResponseList(
                studentRepository.findBySchoolIdAndCurrentClassIdAndIsActiveTrue(
                        CurrentUser.getSchoolId(), classId));
        return ApiResponse.success(students);
    }

    private ClassStreamResponse toClassStreamResponse(AssignmentResponse assignment) {
        List<AssessmentResponse> assessments = assessmentService.listAssessments(
                        CurrentUser.getSchoolId(), CurrentUser.getUserId(),
                        assignment.classId(), assignment.subjectId(), null, null)
                .stream()
                .filter(assessment -> Objects.equals(assessment.streamId(), assignment.streamId()))
                .toList();
        long studentCount = studentRepository.findByCurrentClassIdAndIsActiveTrue(assignment.classId())
                .stream()
                .filter(student -> assignment.streamId() == null
                        || student.getCurrentStream() != null
                        && assignment.streamId().equals(student.getCurrentStream().getId()))
                .count();
        long draftCount = assessments.stream()
                .filter(assessment -> "DRAFT".equalsIgnoreCase(assessment.status()))
                .count();

        return new ClassStreamResponse(
                assignment.classId(),
                assignment.className(),
                assignment.streamId(),
                assignment.streamName(),
                assignment.subjectId(),
                assignment.subjectName(),
                studentCount,
                (long) assessments.size(),
                draftCount
        );
    }

    /** Class and stream assignment details with roster and assessment counts. */
    public record ClassStreamResponse(
            Long classId,
            String className,
            Long streamId,
            String streamName,
            Long subjectId,
            String subjectName,
            Long studentCount,
            Long assessmentCount,
            Long draftCount
    ) {
    }
}
